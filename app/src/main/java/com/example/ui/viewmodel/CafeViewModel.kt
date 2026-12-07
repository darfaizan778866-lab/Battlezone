package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLog
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CafeConfig
import com.example.data.CafeRepository
import com.example.data.DefaultInventoryCatalog
import com.example.data.GamingStation
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.StationCategory
import com.example.data.StationStatus
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class CheckoutDraft(
    val stationId: String,
    val stationCode: String,
    val title: String,
    val subtitle: String,
    val category: StationCategory,
    val unitPriceInr: Long,
    val isTimedStation: Boolean,
    val initialQuantity: Long = 1L,
    val defaultSlotLabel: String = "",
    val supportsLoseToPay: Boolean = false,
)

data class RevenueSummary(
    val todayTotalInr: Long = 0L,
    val weeklyTotalInr: Long = 0L,
    val categoryTotalsToday: Map<StationCategory, Long> = emptyMap(),
    val categoryTotalsWeek: Map<StationCategory, Long> = emptyMap(),
    val todayTransactionsCount: Int = 0,
    val weeklyTransactionsCount: Int = 0,
)

class CafeViewModel(
    private val repository: CafeRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val currentUserPhotoUrl: String?,
    val emailVerified: Boolean,
    requestedAdminPortal: Boolean,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isAdminMode = MutableStateFlow(false)
    val isAdminMode: StateFlow<Boolean> = _isAdminMode.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _checkoutDraft = MutableStateFlow<CheckoutDraft?>(null)
    val checkoutDraft: StateFlow<CheckoutDraft?> = _checkoutDraft.asStateFlow()

    private val _dismissedReviewBookingIds = MutableStateFlow<Set<String>>(emptySet())

    // 1-second heartbeat for live station & booking countdown timers
    val nowEpochMs: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = System.currentTimeMillis(),
    )

    val cafeConfig: StateFlow<CafeConfig> = repository.observeCafeConfig()
        .catch { error ->
            unwrapFirestoreError(error, "observeCafeConfig")
            emit(CafeConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CafeConfig(),
        )

    val stationsState: StateFlow<UiState<List<GamingStation>>> = combine(
        repository.observeStations().asUiState("Failed to load live stations"),
        cafeConfig,
    ) { state, config ->
        when (state) {
            is UiState.Success -> {
                val list = state.data.ifEmpty { DefaultInventoryCatalog.defaultStations(config) }
                UiState.Success(list)
            }
            else -> state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
    )

    val myBookingsState: StateFlow<UiState<List<Booking>>> = repository.observeMyBookings(currentUserId)
        .asUiState("Failed to load your bookings")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminBookingsState: StateFlow<UiState<List<Booking>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                repository.observeAllBookingsForAdmin().asUiState("Failed to load live customer bookings")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                repository.observeActivityLogsForAdmin().asUiState("Failed to load walk-in activity logs")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    // Automatically surface Google Maps review modal when any customer booking completes
    val pendingReviewBooking: StateFlow<Booking?> = combine(
        myBookingsState,
        _dismissedReviewBookingIds,
    ) { state, dismissed ->
        if (state is UiState.Success) {
            state.data.firstOrNull { booking ->
                booking.parsedBookingStatus == BookingStatus.COMPLETED &&
                    !booking.reviewPrompted &&
                    booking.id !in dismissed
            }
        } else {
            null
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
    )

    val revenueSummary: StateFlow<RevenueSummary> = combine(
        adminBookingsState,
        activityLogsState,
    ) { bookingsState, logsState ->
        val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
            .filter {
                it.parsedPaymentStatus == PaymentStatus.VERIFIED &&
                    it.parsedBookingStatus != BookingStatus.CANCELLED
            }
        val logs = (logsState as? UiState.Success)?.data.orEmpty()
        computeRevenueSummary(bookings, logs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = RevenueSummary(),
    )

    init {
        viewModelScope.launch {
            repository.upsertUserProfile(
                uid = currentUserId,
                displayName = currentUserName,
                email = currentUserEmail,
                photoUrl = currentUserPhotoUrl,
            )
            val adminAccess = repository.checkIsAdmin(currentUserId, currentUserEmail, emailVerified)
            _isAdmin.value = adminAccess
            if (adminAccess) {
                repository.ensureDefaultInventorySeeded()
                if (requestedAdminPortal) {
                    _isAdminMode.value = true
                }
            } else if (requestedAdminPortal) {
                _feedbackMessage.value = "Owner Admin access is restricted to the authorized cafe owner account."
            }
        }
    }

    fun toggleAdminMode(enabled: Boolean) {
        if (enabled && !_isAdmin.value) {
            _feedbackMessage.value = "Only the authorized cafe owner account can open the Admin Panel."
            return
        }
        _isAdminMode.value = enabled
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    fun openStationCheckout(station: GamingStation) {
        _checkoutDraft.value = CheckoutDraft(
            stationId = station.id,
            stationCode = station.code,
            title = station.name,
            subtitle = station.specs,
            category = station.parsedCategory,
            unitPriceInr = station.hourlyRate,
            isTimedStation = true,
            initialQuantity = 1L,
        )
    }

    fun openTekkenCoinsCheckout(packCount: Long, config: CafeConfig) {
        val safePacks = packCount.coerceIn(1L, 25L)
        val totalCoins = safePacks * config.tekkenCoinsPerPack
        _checkoutDraft.value = CheckoutDraft(
            stationId = "arcade_tekken3",
            stationCode = "TEKKEN-3",
            title = "Tekken 3 Arcade Coins",
            subtitle = "$safePacks Pack${if (safePacks > 1) "s" else ""} • $totalCoins Coins (₹${config.tekkenCoinPackPrice} = ${config.tekkenCoinsPerPack} coins)",
            category = StationCategory.ARCADE,
            unitPriceInr = config.tekkenCoinPackPrice,
            isTimedStation = false,
            initialQuantity = safePacks,
            defaultSlotLabel = "$safePacks Pack${if (safePacks > 1) "s" else ""} ($totalCoins Coins)",
        )
    }

    fun openBoardGameCheckout(gameName: String, stationId: String, stationCode: String, config: CafeConfig) {
        _checkoutDraft.value = CheckoutDraft(
            stationId = stationId,
            stationCode = stationCode,
            title = "$gameName • Lose to Pay",
            subtitle = "₹${config.boardGamePrice} per match — losing player pays via UPI or counter",
            category = StationCategory.BOARD_GAME,
            unitPriceInr = config.boardGamePrice,
            isTimedStation = false,
            initialQuantity = 1L,
            defaultSlotLabel = "$gameName • Lose to Pay Match",
            supportsLoseToPay = true,
        )
    }

    fun closeCheckout() {
        _checkoutDraft.value = null
    }

    fun submitBooking(
        draft: CheckoutDraft,
        slotLabel: String,
        durationHours: Long,
        quantity: Long,
        paymentMethod: PaymentMethod,
        utrReference: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val multiplier = if (draft.isTimedStation) durationHours.coerceAtLeast(1L) else quantity.coerceAtLeast(1L)
            val totalAmount = draft.unitPriceInr * multiplier
            val result = repository.createBooking(
                customerName = currentUserName,
                customerEmail = currentUserEmail,
                stationId = draft.stationId,
                stationCode = draft.stationCode,
                category = draft.category,
                slotLabel = slotLabel,
                durationHours = if (draft.isTimedStation) durationHours else 0L,
                quantity = multiplier,
                amountInr = totalAmount,
                paymentMethod = paymentMethod,
                utrReference = utrReference,
            )
            _isMutating.value = false
            result.onSuccess {
                _checkoutDraft.value = null
                _feedbackMessage.value = "Booking submitted! Waiting for owner payment confirmation."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Unable to submit booking."
            }
        }
    }

    fun submitUtrForExistingBooking(bookingId: String, method: PaymentMethod, utr: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.submitCustomerUtr(bookingId, method, utr)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "UTR submitted for admin verification."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Could not submit UTR."
            }
        }
    }

    fun cancelMyBooking(bookingId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.cancelPendingBooking(bookingId)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Booking cancelled."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Could not cancel booking."
            }
        }
    }

    fun acknowledgeReviewPrompt(bookingId: String) {
        _dismissedReviewBookingIds.value = _dismissedReviewBookingIds.value + bookingId
        viewModelScope.launch {
            repository.markBookingReviewPrompted(bookingId)
        }
    }

    // --- ADMIN OPERATIONS ---

    fun approveBooking(booking: Booking) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.approveBookingAndStartSession(booking)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "${booking.stationCode} approved & session live!"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to approve booking."
            }
        }
    }

    fun completeBooking(booking: Booking) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.completeBookingAndReleaseStation(booking)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "${booking.stationCode} completed & station freed."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to complete booking."
            }
        }
    }

    fun rejectBooking(bookingId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.rejectBookingPayment(bookingId)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Booking marked rejected."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to reject booking."
            }
        }
    }

    fun setStationStatus(station: GamingStation, newStatus: StationStatus, durationMinutes: Long = 60L) {
        viewModelScope.launch {
            _isMutating.value = true
            val endEpoch = when (newStatus) {
                StationStatus.OCCUPIED -> {
                    if (station.sessionEndEpochMs > System.currentTimeMillis()) {
                        station.sessionEndEpochMs
                    } else {
                        System.currentTimeMillis() + durationMinutes * 60_000L
                    }
                }
                else -> 0L
            }
            val result = repository.updateStationControl(
                stationId = station.id,
                status = newStatus,
                sessionEndEpochMs = endEpoch,
                activeBookingId = if (newStatus == StationStatus.OCCUPIED) station.activeBookingId else "",
            )
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "${station.code} set to ${newStatus.label}."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to update station."
            }
        }
    }

    fun extendStationTimer(station: GamingStation, addMinutes: Long) {
        viewModelScope.launch {
            _isMutating.value = true
            val baseTime = maxOf(System.currentTimeMillis(), station.sessionEndEpochMs)
            val newEnd = baseTime + addMinutes * 60_000L
            val result = repository.updateStationControl(
                stationId = station.id,
                status = StationStatus.OCCUPIED,
                sessionEndEpochMs = newEnd,
                activeBookingId = station.activeBookingId,
            )
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Added +${addMinutes}m to ${station.code}."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to update timer."
            }
        }
    }

    fun logTekkenCoinPack(packs: Long, paymentMethod: PaymentMethod) {
        val cfg = cafeConfig.value
        val coins = packs * cfg.tekkenCoinsPerPack
        val amount = packs * cfg.tekkenCoinPackPrice
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.logWalkInActivity(
                category = StationCategory.ARCADE,
                itemLabel = "Tekken 3 • $coins Coins ($packs Pack${if (packs > 1) "s" else ""})",
                quantity = coins,
                amountInr = amount,
                paymentMethod = paymentMethod,
                note = "₹${cfg.tekkenCoinPackPrice} = ${cfg.tekkenCoinsPerPack} coins",
            )
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Logged Tekken 3: $coins coins (₹$amount)"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to log coins."
            }
        }
    }

    fun logBoardGameMatch(gameName: String, paymentMethod: PaymentMethod) {
        val cfg = cafeConfig.value
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.logWalkInActivity(
                category = StationCategory.BOARD_GAME,
                itemLabel = "$gameName • Lose to Pay Match",
                quantity = 1L,
                amountInr = cfg.boardGamePrice,
                paymentMethod = paymentMethod,
                note = "Lose to Pay ₹${cfg.boardGamePrice}",
            )
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Logged $gameName match (₹${cfg.boardGamePrice})"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to log board game."
            }
        }
    }

    fun saveCafeSettings(updatedConfig: CafeConfig) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveCafeConfigAndSyncRates(updatedConfig)
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Cafe settings, rates & UPI config saved!"
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Failed to save settings."
            }
        }
    }

    fun seedInventoryNow() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.ensureDefaultInventorySeeded()
            _isMutating.value = false
            result.onSuccess {
                _feedbackMessage.value = "Inventory synced to Firestore."
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Could not sync inventory."
            }
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackMessage: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = unwrapFirestoreError(error, fallbackMessage)
                emit(UiState.Error(rootError.message ?: fallbackMessage))
            }

    private fun unwrapFirestoreError(error: Throwable, contextLabel: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error in $contextLabel", rootError)
        return rootError
    }

    private fun computeRevenueSummary(
        verifiedBookings: List<Booking>,
        logs: List<ActivityLog>,
    ): RevenueSummary {
        val startOfDayMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val startOfWeekMs = System.currentTimeMillis() - 7L * 24L * 3_600_000L

        val todayMap = mutableMapOf<StationCategory, Long>()
        val weekMap = mutableMapOf<StationCategory, Long>()
        var todayTotal = 0L
        var weekTotal = 0L
        var todayCount = 0
        var weekCount = 0

        verifiedBookings.forEach { b ->
            val tsMs = (b.createdAt?.toDate()?.time) ?: System.currentTimeMillis()
            val cat = b.parsedCategory
            if (tsMs >= startOfWeekMs) {
                weekTotal += b.amountInr
                weekCount++
                weekMap[cat] = (weekMap[cat] ?: 0L) + b.amountInr
            }
            if (tsMs >= startOfDayMs) {
                todayTotal += b.amountInr
                todayCount++
                todayMap[cat] = (todayMap[cat] ?: 0L) + b.amountInr
            }
        }

        logs.forEach { log ->
            val tsMs = (log.createdAt?.toDate()?.time) ?: System.currentTimeMillis()
            val cat = log.parsedCategory
            if (tsMs >= startOfWeekMs) {
                weekTotal += log.amountInr
                weekCount++
                weekMap[cat] = (weekMap[cat] ?: 0L) + log.amountInr
            }
            if (tsMs >= startOfDayMs) {
                todayTotal += log.amountInr
                todayCount++
                todayMap[cat] = (todayMap[cat] ?: 0L) + log.amountInr
            }
        }

        return RevenueSummary(
            todayTotalInr = todayTotal,
            weeklyTotalInr = weekTotal,
            categoryTotalsToday = todayMap,
            categoryTotalsWeek = weekMap,
            todayTransactionsCount = todayCount,
            weeklyTransactionsCount = weekCount,
        )
    }

    private companion object {
        const val TAG = "CafeViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

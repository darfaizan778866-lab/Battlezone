package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CafeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    suspend fun upsertUserProfile(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String?,
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Signed-in user mismatch" }
            val safeName = displayName.trim().ifBlank { "Gamer" }.take(80)
            val safeEmail = email.trim().ifBlank { "player@gmail.com" }.take(120)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (!photoUrl.isNullOrBlank()) {
                        put("photoUrl", photoUrl.take(500))
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    put("email", safeEmail)
                    if (!photoUrl.isNullOrBlank()) {
                        put("photoUrl", photoUrl.take(500))
                    }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (uid.isBlank()) return false
        if (emailVerified && email.equals(BOOTSTRAPPED_OWNER_EMAIL, ignoreCase = true)) {
            return true
        }
        val path = "admins/$uid"
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    fun observeCafeConfig(): Flow<CafeConfig> = flow {
        val uid = requireUserId()
        val path = "cafe_config/main"
        emitAll(
            db.collection("cafe_config").document("main")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CafeConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: CafeConfig()
                    } else {
                        CafeConfig()
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeStations(): Flow<List<GamingStation>> = flow {
        val uid = requireUserId()
        val path = "stations"
        emitAll(
            db.collection("stations")
                .whereEqualTo("publicCatalog", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GamingStation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayOrder }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user booking query" }
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Booking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllBookingsForAdmin(): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Booking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeActivityLogsForAdmin(): Flow<List<ActivityLog>> = flow {
        val uid = requireUserId()
        val path = "activity_logs"
        emitAll(
            db.collection("activity_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivityLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    /**
     * Seeds default cafe_config/main and all 7 gaming stations (PS5 x3, PC x1, G29 x1, VR x2)
     * if they have not yet been initialized in Firestore (Admin-only).
     */
    suspend fun ensureDefaultInventorySeeded(): Result<Unit> {
        val path = "stations"
        return try {
            requireUserId()
            val configRef = db.collection("cafe_config").document("main")
            val configSnap = configRef.get().await()
            val stationsSnap = db.collection("stations")
                .whereEqualTo("publicCatalog", true)
                .get()
                .await()

            val batch = db.batch()
            var hasWrites = false

            if (!configSnap.exists()) {
                val defaults = CafeConfig()
                batch.set(configRef, cafeConfigToMap(defaults))
                hasWrites = true
            }

            if (stationsSnap.isEmpty) {
                val activeConfig = configSnap.toObject(CafeConfig::class.java) ?: CafeConfig()
                DefaultInventoryCatalog.defaultStations(activeConfig).forEach { station ->
                    val ref = db.collection("stations").document(station.id)
                    batch.set(ref, stationToMap(station))
                }
                hasWrites = true
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createBooking(
        customerName: String,
        customerEmail: String,
        stationId: String,
        stationCode: String,
        category: StationCategory,
        slotLabel: String,
        durationHours: Long,
        quantity: Long,
        amountInr: Long,
        paymentMethod: PaymentMethod,
        utrReference: String,
    ): Result<String> {
        var docPath = "bookings"
        return try {
            val uid = requireUserId()
            val cleanName = customerName.trim().ifBlank { "Player" }.take(80)
            val cleanEmail = customerEmail.trim().ifBlank { "player@gmail.com" }.take(120)
            val cleanStationId = stationId.trim().take(64)
            val cleanStationCode = stationCode.trim().take(30)
            val cleanSlot = slotLabel.trim().take(80)
            val cleanUtr = utrReference.trim().take(40)
            require(cleanStationId.isNotEmpty() && cleanStationCode.isNotEmpty() && cleanSlot.isNotEmpty()) {
                "Booking details are incomplete."
            }
            require(durationHours in 0L..12L) { "Duration must be between 0 and 12 hours." }
            require(quantity in 1L..50L) { "Quantity must be between 1 and 50." }
            require(amountInr in 1L..100000L) { "Amount is out of range." }

            val paymentStatus = if (cleanUtr.isNotEmpty()) {
                PaymentStatus.SUBMITTED.name
            } else {
                PaymentStatus.PENDING.name
            }

            val docRef = db.collection("bookings").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "customerName" to cleanName,
                "customerEmail" to cleanEmail,
                "stationId" to cleanStationId,
                "stationCode" to cleanStationCode,
                "category" to category.name,
                "slotLabel" to cleanSlot,
                "durationHours" to durationHours,
                "quantity" to quantity,
                "amountInr" to amountInr,
                "paymentMethod" to paymentMethod.name,
                "utrReference" to cleanUtr,
                "paymentStatus" to paymentStatus,
                "bookingStatus" to BookingStatus.PENDING.name,
                "reviewPrompted" to false,
                "sessionEndEpochMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitCustomerUtr(
        bookingId: String,
        paymentMethod: PaymentMethod,
        utrReference: String,
    ): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            val cleanUtr = utrReference.trim().take(40)
            require(bookingId.isNotBlank()) { "Invalid booking ID." }
            require(cleanUtr.length >= 6) { "Please enter a valid UTR / Transaction Reference (at least 6 characters)." }

            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "utrReference" to cleanUtr,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to PaymentStatus.SUBMITTED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingBooking(bookingId: String): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank()) { "Invalid booking ID." }
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "bookingStatus" to BookingStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markBookingReviewPrompted(bookingId: String): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank()) { "Invalid booking ID." }
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "reviewPrompted" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ADMIN ACTIONS ---

    suspend fun approveBookingAndStartSession(booking: Booking): Result<Unit> {
        val docPath = "bookings/${booking.id}"
        return try {
            requireUserId()
            require(booking.id.isNotBlank()) { "Invalid booking ID." }

            val isTimedHardware = booking.parsedCategory in setOf(
                StationCategory.PS5,
                StationCategory.PC,
                StationCategory.RACING,
                StationCategory.VR,
            )
            val durationMs = (booking.durationHours.coerceAtLeast(1L)) * 3_600_000L
            val endEpochMs = if (isTimedHardware) System.currentTimeMillis() + durationMs else 0L
            val targetBookingStatus = if (isTimedHardware) BookingStatus.ACTIVE.name else BookingStatus.COMPLETED.name

            val batch = db.batch()
            val bookingRef = db.collection("bookings").document(booking.id)
            batch.update(
                bookingRef,
                mapOf(
                    "paymentStatus" to PaymentStatus.VERIFIED.name,
                    "bookingStatus" to targetBookingStatus,
                    "sessionEndEpochMs" to endEpochMs,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            if (isTimedHardware && booking.stationId.isNotBlank()) {
                val stationRef = db.collection("stations").document(booking.stationId)
                val stationExists = stationRef.get().await().exists()
                if (stationExists) {
                    batch.update(
                        stationRef,
                        mapOf(
                            "status" to StationStatus.OCCUPIED.name,
                            "sessionEndEpochMs" to endEpochMs,
                            "activeBookingId" to booking.id,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeBookingAndReleaseStation(booking: Booking): Result<Unit> {
        val docPath = "bookings/${booking.id}"
        return try {
            requireUserId()
            require(booking.id.isNotBlank()) { "Invalid booking ID." }

            val batch = db.batch()
            val bookingRef = db.collection("bookings").document(booking.id)
            batch.update(
                bookingRef,
                mapOf(
                    "paymentStatus" to PaymentStatus.VERIFIED.name,
                    "bookingStatus" to BookingStatus.COMPLETED.name,
                    "sessionEndEpochMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val isTimedHardware = booking.parsedCategory in setOf(
                StationCategory.PS5,
                StationCategory.PC,
                StationCategory.RACING,
                StationCategory.VR,
            )
            if (isTimedHardware && booking.stationId.isNotBlank()) {
                val stationRef = db.collection("stations").document(booking.stationId)
                val stationSnap = stationRef.get().await()
                if (stationSnap.exists()) {
                    batch.update(
                        stationRef,
                        mapOf(
                            "status" to StationStatus.AVAILABLE.name,
                            "sessionEndEpochMs" to 0L,
                            "activeBookingId" to "",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectBookingPayment(bookingId: String): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank()) { "Invalid booking ID." }
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "paymentStatus" to PaymentStatus.REJECTED.name,
                    "bookingStatus" to BookingStatus.CANCELLED.name,
                    "sessionEndEpochMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStationControl(
        stationId: String,
        status: StationStatus,
        sessionEndEpochMs: Long,
        activeBookingId: String = "",
    ): Result<Unit> {
        val docPath = "stations/$stationId"
        return try {
            requireUserId()
            require(stationId.isNotBlank()) { "Invalid station ID." }
            val safeEnd = sessionEndEpochMs.coerceIn(0L, 4_102_444_800_000L)
            db.collection("stations").document(stationId).update(
                mapOf(
                    "status" to status.name,
                    "sessionEndEpochMs" to safeEnd,
                    "activeBookingId" to activeBookingId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logWalkInActivity(
        category: StationCategory,
        itemLabel: String,
        quantity: Long,
        amountInr: Long,
        paymentMethod: PaymentMethod,
        note: String = "",
    ): Result<Unit> {
        var docPath = "activity_logs"
        return try {
            val uid = requireUserId()
            val cleanLabel = itemLabel.trim().take(80)
            require(cleanLabel.isNotEmpty()) { "Activity label cannot be empty." }
            require(quantity in 1L..100L) { "Quantity out of range." }
            require(amountInr in 1L..100000L) { "Amount out of range." }

            val docRef = db.collection("activity_logs").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "loggedByUid" to uid,
                    "category" to category.name,
                    "itemLabel" to cleanLabel,
                    "quantity" to quantity,
                    "amountInr" to amountInr,
                    "paymentMethod" to paymentMethod.name,
                    "note" to note.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCafeConfigAndSyncRates(config: CafeConfig): Result<Unit> {
        val docPath = "cafe_config/main"
        return try {
            requireUserId()
            val sanitized = config.copy(
                cafeName = config.cafeName.trim().ifBlank { "Nexus Arena" }.take(60),
                ps5HourlyRate = config.ps5HourlyRate.coerceIn(10L, 10000L),
                pcHourlyRate = config.pcHourlyRate.coerceIn(10L, 10000L),
                racingHourlyRate = config.racingHourlyRate.coerceIn(10L, 10000L),
                vrHourlyRate = config.vrHourlyRate.coerceIn(10L, 10000L),
                tekkenCoinPackPrice = config.tekkenCoinPackPrice.coerceIn(1L, 1000L),
                tekkenCoinsPerPack = config.tekkenCoinsPerPack.coerceIn(1L, 100L),
                boardGamePrice = config.boardGamePrice.coerceIn(1L, 1000L),
                upiId = config.upiId.trim().take(100),
                upiPayeeName = config.upiPayeeName.trim().ifBlank { "Nexus Arena" }.take(80),
                gpayQrBase64 = config.gpayQrBase64.take(160000),
                paytmQrBase64 = config.paytmQrBase64.take(160000),
                googleMapsReviewUrl = config.googleMapsReviewUrl.trim().take(500),
            )

            val batch = db.batch()
            val configRef = db.collection("cafe_config").document("main")
            batch.set(configRef, cafeConfigToMap(sanitized))

            // Keep station hourly rates synchronized with admin pricing updates
            val stationsSnap = db.collection("stations")
                .whereEqualTo("publicCatalog", true)
                .get()
                .await()
            stationsSnap.documents.forEach { doc ->
                val cat = StationCategory.fromRaw(doc.getString("category") ?: "PS5")
                val newRate = when (cat) {
                    StationCategory.PS5 -> sanitized.ps5HourlyRate
                    StationCategory.PC -> sanitized.pcHourlyRate
                    StationCategory.RACING -> sanitized.racingHourlyRate
                    StationCategory.VR -> sanitized.vrHourlyRate
                    else -> sanitized.ps5HourlyRate
                }
                batch.update(
                    doc.reference,
                    mapOf(
                        "hourlyRate" to newRate,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun cafeConfigToMap(config: CafeConfig): Map<String, Any> = mapOf(
        "cafeName" to config.cafeName,
        "ps5HourlyRate" to config.ps5HourlyRate,
        "pcHourlyRate" to config.pcHourlyRate,
        "racingHourlyRate" to config.racingHourlyRate,
        "vrHourlyRate" to config.vrHourlyRate,
        "tekkenCoinPackPrice" to config.tekkenCoinPackPrice,
        "tekkenCoinsPerPack" to config.tekkenCoinsPerPack,
        "boardGamePrice" to config.boardGamePrice,
        "upiId" to config.upiId,
        "upiPayeeName" to config.upiPayeeName,
        "gpayQrBase64" to config.gpayQrBase64,
        "paytmQrBase64" to config.paytmQrBase64,
        "googleMapsReviewUrl" to config.googleMapsReviewUrl,
        "cafeMenuEnabled" to config.cafeMenuEnabled,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun stationToMap(station: GamingStation): Map<String, Any> = mapOf(
        "code" to station.code,
        "name" to station.name,
        "category" to station.category,
        "specs" to station.specs,
        "status" to station.status,
        "hourlyRate" to station.hourlyRate,
        "sessionEndEpochMs" to station.sessionEndEpochMs,
        "activeBookingId" to station.activeBookingId,
        "displayOrder" to station.displayOrder,
        "publicCatalog" to true,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}

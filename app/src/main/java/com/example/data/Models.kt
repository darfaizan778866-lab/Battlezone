package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_OWNER_EMAIL = "darfaizan778866@gmail.com"

enum class StationCategory(val displayName: String, val shortLabel: String) {
    PS5("PlayStation 5", "PS5"),
    PC("Gaming PC", "PC"),
    RACING("Racing Sim G29", "G29"),
    VR("VR Meta Quest 3", "VR"),
    ARCADE("Tekken 3 Arcade", "Arcade"),
    BOARD_GAME("Carrom & Ludo", "Board");

    companion object {
        fun fromRaw(raw: String): StationCategory =
            entries.firstOrNull { it.name == raw } ?: PS5
    }
}

enum class StationStatus(val label: String) {
    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    MAINTENANCE("Maintenance");

    companion object {
        fun fromRaw(raw: String): StationStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class PaymentMethod(val label: String) {
    GPAY("Google Pay"),
    PAYTM("Paytm UPI"),
    LOSE_TO_PAY("Lose to Pay"),
    CASH("Cash Counter");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: GPAY
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    SUBMITTED("UTR Submitted"),
    VERIFIED("Verified"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class BookingStatus(val label: String) {
    PENDING("Pending"),
    ACTIVE("Active Session"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class CafeConfig(
    @DocumentId val id: String = "main",
    val cafeName: String = "Nexus Arena",
    val ps5HourlyRate: Long = 150L,
    val pcHourlyRate: Long = 100L,
    val racingHourlyRate: Long = 200L,
    val vrHourlyRate: Long = 250L,
    val tekkenCoinPackPrice: Long = 10L,
    val tekkenCoinsPerPack: Long = 4L,
    val boardGamePrice: Long = 20L,
    val upiId: String = "nexusarena@okicici",
    val upiPayeeName: String = "Nexus Arena Gaming Cafe",
    val gpayQrBase64: String = "",
    val paytmQrBase64: String = "",
    val googleMapsReviewUrl: String = "https://maps.google.com/?q=Nexus+Arena+Gaming+Cafe",
    val cafeMenuEnabled: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GamingStation(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val category: String = StationCategory.PS5.name,
    val specs: String = "",
    val status: String = StationStatus.AVAILABLE.name,
    val hourlyRate: Long = 150L,
    val sessionEndEpochMs: Long = 0L,
    val activeBookingId: String = "",
    val displayOrder: Long = 0L,
    val publicCatalog: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: StationCategory get() = StationCategory.fromRaw(category)
    val parsedStatus: StationStatus get() = StationStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val stationId: String = "",
    val stationCode: String = "",
    val category: String = StationCategory.PS5.name,
    val slotLabel: String = "",
    val durationHours: Long = 1L,
    val quantity: Long = 1L,
    val amountInr: Long = 150L,
    val paymentMethod: String = PaymentMethod.GPAY.name,
    val utrReference: String = "",
    val paymentStatus: String = PaymentStatus.SUBMITTED.name,
    val bookingStatus: String = BookingStatus.PENDING.name,
    val reviewPrompted: Boolean = false,
    val sessionEndEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: StationCategory get() = StationCategory.fromRaw(category)
    val parsedPaymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val parsedPaymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val parsedBookingStatus: BookingStatus get() = BookingStatus.fromRaw(bookingStatus)
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val loggedByUid: String = "",
    val category: String = StationCategory.ARCADE.name,
    val itemLabel: String = "",
    val quantity: Long = 1L,
    val amountInr: Long = 10L,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val parsedCategory: StationCategory get() = StationCategory.fromRaw(category)
    val parsedPaymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object DefaultInventoryCatalog {
    fun defaultStations(config: CafeConfig = CafeConfig()): List<GamingStation> = listOf(
        GamingStation(
            id = "ps5_1",
            code = "PS5-1",
            name = "PlayStation 5 • Bay 1",
            category = StationCategory.PS5.name,
            specs = "4K 120Hz OLED • 2x DualSense • FIFA / GTA / Spider-Man",
            status = StationStatus.AVAILABLE.name,
            hourlyRate = config.ps5HourlyRate,
            displayOrder = 1L,
        ),
        GamingStation(
            id = "ps5_2",
            code = "PS5-2",
            name = "PlayStation 5 • Bay 2",
            category = StationCategory.PS5.name,
            specs = "4K 120Hz OLED • 2x DualSense • Co-Op Ready",
            status = StationStatus.AVAILABLE.name,
            hourlyRate = config.ps5HourlyRate,
            displayOrder = 2L,
        ),
        GamingStation(
            id = "ps5_3",
            code = "PS5-3",
            name = "PlayStation 5 • Bay 3",
            category = StationCategory.PS5.name,
            specs = "4K 120Hz OLED • Pro Headset • VIP Couch",
            status = StationStatus.AVAILABLE.name,
            hourlyRate = config.ps5HourlyRate,
            displayOrder = 3L,
        ),
        GamingStation(
            id = "pc_1",
            code = "PC-1",
            name = "Esports Gaming PC",
            category = StationCategory.PC.name,
            specs = "RTX 4080 • 240Hz Monitor • Mechanical RGB Gear",
            status = StationStatus.AVAILABLE.name,
            hourlyRate = config.pcHourlyRate,
            displayOrder = 4L,
        ),
        GamingStation(
            id = "g29_1",
            code = "G29-1",
            name = "Logitech G29 Racing Sim",
            category = StationCategory.RACING.name,
            specs = "Force Feedback Wheel • Pedals & Shifter • Bucket Cockpit",
            status = StationStatus.AVAILABLE.name,
            hourlyRate = config.racingHourlyRate,
            displayOrder = 5L,
        ),
        GamingStation(
            id = "vr_1",
            code = "VR-1",
            name = "Meta Quest 3 • Arena 1",
            category = StationCategory.VR.name,
            specs = "Mixed Reality 4K+ • 6DoF Touch Plus • Beat Saber / Half-Life",
            status = StationStatus.AVAILABLE.name,
            hourlyRate = config.vrHourlyRate,
            displayOrder = 6L,
        ),
        GamingStation(
            id = "vr_2",
            code = "VR-2",
            name = "Meta Quest 3 • Arena 2",
            category = StationCategory.VR.name,
            specs = "Mixed Reality 4K+ • Co-Op VR Zone • Full Room Scale",
            status = StationStatus.AVAILABLE.name,
            hourlyRate = config.vrHourlyRate,
            displayOrder = 7L,
        ),
    )
}

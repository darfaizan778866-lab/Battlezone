package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.ImageQrUtils
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.UiState
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.categoryAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceContainer
import com.example.ui.theme.ObsidianSurfaceContainerHigh

@Composable
fun MyBookingsScreen(
    bookingsState: UiState<List<Booking>>,
    nowEpochMs: Long,
    onSubmitUtr: (bookingId: String, method: PaymentMethod, utr: String) -> Unit,
    onCancelBooking: (bookingId: String) -> Unit,
    onOpenGoogleMapsReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var utrDialogBooking by remember { mutableStateOf<Booking?>(null) }

    when (bookingsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = bookingsState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeonCrimson,
                    textAlign = TextAlign.Center,
                )
            }
        }

        is UiState.Success -> {
            val bookings = bookingsState.data
            if (bookings.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.ConfirmationNumber,
                            contentDescription = null,
                            tint = ElectricCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(64.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No Bookings Yet",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pick a PS5, Gaming PC, G29 Racing Sim, VR headset, or Tekken 3 coin pack from the Arena tab to get started.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            text = "MY BOOKINGS & PASSES (${bookings.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan,
                        )
                    }
                    items(bookings, key = { it.id }) { booking ->
                        CustomerBookingCard(
                            booking = booking,
                            nowEpochMs = nowEpochMs,
                            onAddUtr = { utrDialogBooking = booking },
                            onCancel = { onCancelBooking(booking.id) },
                            onRateMaps = onOpenGoogleMapsReview,
                        )
                    }
                }
            }
        }
    }

    val targetBooking = utrDialogBooking
    if (targetBooking != null) {
        var utrInput by remember(targetBooking.id) { mutableStateOf(targetBooking.utrReference) }
        AlertDialog(
            onDismissRequest = { utrDialogBooking = null },
            containerColor = ObsidianSurfaceContainerHigh,
            title = { Text("Submit UPI UTR Reference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your 12-digit GPay/Paytm UTR number for ${targetBooking.stationCode} (₹${targetBooking.amountInr}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { if (it.length <= 40) utrInput = it },
                        label = { Text("UTR / Ref Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitUtr(targetBooking.id, targetBooking.parsedPaymentMethod, utrInput)
                        utrDialogBooking = null
                    },
                    enabled = utrInput.trim().length >= 6,
                ) {
                    Text("Submit UTR")
                }
            },
            dismissButton = {
                TextButton(onClick = { utrDialogBooking = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun CustomerBookingCard(
    booking: Booking,
    nowEpochMs: Long,
    onAddUtr: () -> Unit,
    onCancel: () -> Unit,
    onRateMaps: () -> Unit,
) {
    val accent = categoryAccent(booking.parsedCategory)
    val remainingMs = (booking.sessionEndEpochMs - nowEpochMs).coerceAtLeast(0L)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.stationCode,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = booking.slotLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = "₹${booking.amountInr}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookingStatusBadge(status = booking.parsedBookingStatus)
                PaymentStatusBadge(status = booking.parsedPaymentStatus)
            }

            if (booking.parsedBookingStatus == BookingStatus.ACTIVE && remainingMs > 0L) {
                Surface(
                    color = ElectricCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LIVE SESSION TIME LEFT: ${ImageQrUtils.formatCountdown(remainingMs)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${booking.parsedPaymentMethod.label}" +
                        if (booking.utrReference.isNotBlank()) " • UTR: ${booking.utrReference}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }

            // Action row based on booking state
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (booking.parsedBookingStatus == BookingStatus.PENDING) {
                    if (booking.parsedPaymentStatus == PaymentStatus.PENDING) {
                        Button(
                            onClick = onAddUtr,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_utr_${booking.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianBackground,
                            ),
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add UTR")
                        }
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_booking_${booking.id}"),
                        border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCrimson),
                    ) {
                        Text("Cancel")
                    }
                }

                if (booking.parsedBookingStatus == BookingStatus.COMPLETED) {
                    Button(
                        onClick = onRateMaps,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonAmber,
                            contentColor = Color(0xFF1F1400),
                        ),
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rate Session on Google Maps", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

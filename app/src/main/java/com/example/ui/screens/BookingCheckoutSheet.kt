package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CafeConfig
import com.example.data.ImageQrUtils
import com.example.data.PaymentMethod
import com.example.ui.components.UpiQrDisplayBox
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceContainer
import com.example.ui.viewmodel.CheckoutDraft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingCheckoutSheet(
    draft: CheckoutDraft,
    cafeConfig: CafeConfig,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onConfirmBooking: (
        slotLabel: String,
        durationHours: Long,
        quantity: Long,
        paymentMethod: PaymentMethod,
        utrReference: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val timeSlots = remember {
        listOf(
            "Start Now",
            "In 30 mins",
            "Today • 5:00 PM",
            "Today • 7:00 PM",
            "Today • 9:00 PM",
        )
    }

    var selectedSlot by remember {
        mutableStateOf(
            if (draft.isTimedStation) timeSlots.first() else draft.defaultSlotLabel
        )
    }
    var selectedHours by remember { mutableLongStateOf(1L) }
    var selectedPayment by remember {
        mutableStateOf(if (draft.supportsLoseToPay) PaymentMethod.LOSE_TO_PAY else PaymentMethod.GPAY)
    }
    var utrReference by remember { mutableStateOf("") }

    val multiplier = if (draft.isTimedStation) selectedHours else draft.initialQuantity
    val totalAmountInr = draft.unitPriceInr * multiplier
    val finalSlotLabel = if (draft.isTimedStation) {
        "$selectedSlot • ${selectedHours}h"
    } else {
        draft.defaultSlotLabel
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UPI CHECKOUT",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                    )
                    Text(
                        text = draft.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = draft.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = ElectricCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ElectricCyan),
                ) {
                    Text(
                        text = "₹$totalAmountInr",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            // Slot & Duration picker for timed gaming stations
            if (draft.isTimedStation) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select Time Slot",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(timeSlots) { slot ->
                            FilterChip(
                                selected = selectedSlot == slot,
                                onClick = { selectedSlot = slot },
                                label = { Text(slot) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBackground,
                                ),
                            )
                        }
                    }

                    Text(
                        text = "Session Duration",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1L, 2L, 3L, 4L).forEach { hrs ->
                            FilterChip(
                                selected = selectedHours == hrs,
                                onClick = { selectedHours = hrs },
                                label = { Text("${hrs}h • ₹${hrs * draft.unitPriceInr}") },
                                modifier = Modifier.testTag("duration_${hrs}h"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonMagenta,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Payment Rail Selector (GPay / Paytm / Lose to Pay)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose Payment Method",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val paymentOptions = buildList {
                        add(PaymentMethod.GPAY)
                        add(PaymentMethod.PAYTM)
                        if (draft.supportsLoseToPay) add(PaymentMethod.LOSE_TO_PAY)
                    }
                    paymentOptions.forEach { method ->
                        FilterChip(
                            selected = selectedPayment == method,
                            onClick = { selectedPayment = method },
                            label = { Text(method.label) },
                            modifier = Modifier.testTag("pay_method_${method.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBackground,
                            ),
                        )
                    }
                }
            }

            // QR Code + Direct UPI Deep Link Card (when GPay or Paytm selected)
            if (selectedPayment == PaymentMethod.GPAY || selectedPayment == PaymentMethod.PAYTM) {
                val activeQrBase64 = when (selectedPayment) {
                    PaymentMethod.GPAY -> cafeConfig.gpayQrBase64.ifBlank { cafeConfig.paytmQrBase64 }
                    PaymentMethod.PAYTM -> cafeConfig.paytmQrBase64.ifBlank { cafeConfig.gpayQrBase64 }
                    else -> ""
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurfaceContainer,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UpiQrDisplayBox(
                            qrBase64 = activeQrBase64,
                            upiId = cafeConfig.upiId,
                            label = selectedPayment.label,
                        )

                        // Copyable UPI ID row
                        Surface(
                            color = ObsidianBackground,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Merchant UPI ID",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = cafeConfig.upiId.ifBlank { "Set in Admin Settings" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(cafeConfig.upiId))
                                        onShowMessage("UPI ID copied to clipboard")
                                    },
                                    modifier = Modifier.testTag("copy_upi_id_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy UPI ID",
                                        tint = ElectricCyan,
                                    )
                                }
                            }
                        }

                        // Direct UPI Deep Link Button (upi://pay?...)
                        OutlinedButton(
                            onClick = {
                                val launched = ImageQrUtils.launchUpiPayment(
                                    context = context,
                                    upiId = cafeConfig.upiId,
                                    payeeName = cafeConfig.upiPayeeName,
                                    amountInr = totalAmountInr,
                                    transactionNote = "${draft.stationCode} $finalSlotLabel",
                                    preferredApp = selectedPayment,
                                )
                                if (!launched) {
                                    onShowMessage("No UPI app detected on this device. Scan the QR above or enter your UTR after paying.")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("upi_deep_link_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, NeonEmerald),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pay ₹$totalAmountInr via ${selectedPayment.label}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // UTR Reference Number Input
                OutlinedTextField(
                    value = utrReference,
                    onValueChange = { if (it.length <= 40) utrReference = it },
                    label = { Text("UPI UTR / Transaction Reference Number") },
                    placeholder = { Text("e.g. 428910394812 (or leave blank for admin approval)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("utr_reference_input"),
                    shape = RoundedCornerShape(14.dp),
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceContainer,
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Lose to Pay Mode: Play your match first! Whoever loses settles ₹$totalAmountInr via GPay, Paytm, or Cash at the counter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonAmber,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            // Confirm Booking Button
            Button(
                onClick = {
                    onConfirmBooking(
                        finalSlotLabel,
                        if (draft.isTimedStation) selectedHours else 0L,
                        multiplier,
                        selectedPayment,
                        utrReference.trim(),
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_booking_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianBackground,
                ),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = ObsidianBackground,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Confirm Booking • ₹$totalAmountInr",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

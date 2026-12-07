package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CafeConfig
import com.example.data.ImageQrUtils
import com.example.ui.components.UpiQrDisplayBox
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceContainer

@Composable
fun AdminSettingsTab(
    cafeConfig: CafeConfig,
    isSaving: Boolean,
    onSaveConfig: (CafeConfig) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var cafeName by remember { mutableStateOf(cafeConfig.cafeName) }
    var ps5Rate by remember { mutableStateOf(cafeConfig.ps5HourlyRate.toString()) }
    var pcRate by remember { mutableStateOf(cafeConfig.pcHourlyRate.toString()) }
    var racingRate by remember { mutableStateOf(cafeConfig.racingHourlyRate.toString()) }
    var vrRate by remember { mutableStateOf(cafeConfig.vrHourlyRate.toString()) }
    var tekkenPrice by remember { mutableStateOf(cafeConfig.tekkenCoinPackPrice.toString()) }
    var tekkenCoins by remember { mutableStateOf(cafeConfig.tekkenCoinsPerPack.toString()) }
    var boardPrice by remember { mutableStateOf(cafeConfig.boardGamePrice.toString()) }
    var upiId by remember { mutableStateOf(cafeConfig.upiId) }
    var upiPayeeName by remember { mutableStateOf(cafeConfig.upiPayeeName) }
    var gpayQrBase64 by remember { mutableStateOf(cafeConfig.gpayQrBase64) }
    var paytmQrBase64 by remember { mutableStateOf(cafeConfig.paytmQrBase64) }
    var mapsUrl by remember { mutableStateOf(cafeConfig.googleMapsReviewUrl) }
    var cafeMenuEnabled by remember { mutableStateOf(cafeConfig.cafeMenuEnabled) }

    LaunchedEffect(cafeConfig) {
        cafeName = cafeConfig.cafeName
        ps5Rate = cafeConfig.ps5HourlyRate.toString()
        pcRate = cafeConfig.pcHourlyRate.toString()
        racingRate = cafeConfig.racingHourlyRate.toString()
        vrRate = cafeConfig.vrHourlyRate.toString()
        tekkenPrice = cafeConfig.tekkenCoinPackPrice.toString()
        tekkenCoins = cafeConfig.tekkenCoinsPerPack.toString()
        boardPrice = cafeConfig.boardGamePrice.toString()
        upiId = cafeConfig.upiId
        upiPayeeName = cafeConfig.upiPayeeName
        gpayQrBase64 = cafeConfig.gpayQrBase64
        paytmQrBase64 = cafeConfig.paytmQrBase64
        mapsUrl = cafeConfig.googleMapsReviewUrl
        cafeMenuEnabled = cafeConfig.cafeMenuEnabled
    }

    // Zero-permission Android Photo Picker for GPay QR image
    val gpayQrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ImageQrUtils.encodeQrUriToBase64(context, uri)
                .onSuccess { encoded ->
                    gpayQrBase64 = encoded
                    onShowMessage("GPay QR loaded! Tap 'Save All Settings' to publish.")
                }
                .onFailure { err ->
                    onShowMessage(err.message ?: "Failed to read QR image.")
                }
        }
    }

    // Zero-permission Android Photo Picker for Paytm QR image
    val paytmQrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ImageQrUtils.encodeQrUriToBase64(context, uri)
                .onSuccess { encoded ->
                    paytmQrBase64 = encoded
                    onShowMessage("Paytm QR loaded! Tap 'Save All Settings' to publish.")
                }
                .onFailure { err ->
                    onShowMessage(err.message ?: "Failed to read QR image.")
                }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Pricing & Cafe Branding
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "CAFE BRANDING & HOURLY PRICING (₹)",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                    )
                    OutlinedTextField(
                        value = cafeName,
                        onValueChange = { if (it.length <= 60) cafeName = it },
                        label = { Text("Cafe Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RateField("PS5 (₹/hr)", ps5Rate, { ps5Rate = it }, Modifier.weight(1f))
                        RateField("Gaming PC (₹/hr)", pcRate, { pcRate = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RateField("G29 Racing (₹/hr)", racingRate, { racingRate = it }, Modifier.weight(1f))
                        RateField("VR Quest 3 (₹/hr)", vrRate, { vrRate = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RateField("Tekken Pack (₹)", tekkenPrice, { tekkenPrice = it }, Modifier.weight(1f))
                        RateField("Coins / Pack", tekkenCoins, { tekkenCoins = it }, Modifier.weight(1f))
                        RateField("Carrom/Ludo (₹)", boardPrice, { boardPrice = it }, Modifier.weight(1f))
                    }
                }
            }
        }

        // 2. UPI ID & Custom GPay / Paytm QR Upload
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = NeonEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "UPI PAYMENT & CUSTOM QR CODES",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonEmerald,
                        )
                    }
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { if (it.length <= 100) upiId = it },
                        label = { Text("Merchant UPI ID (e.g. yourcafe@okicici)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_upi_id_input"),
                    )
                    OutlinedTextField(
                        value = upiPayeeName,
                        onValueChange = { if (it.length <= 80) upiPayeeName = it },
                        label = { Text("UPI Payee / Business Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // GPay Custom QR Upload
                    QrUploadRow(
                        label = "Google Pay (GPay) QR",
                        qrBase64 = gpayQrBase64,
                        upiId = upiId,
                        uploadTag = "upload_gpay_qr_button",
                        onUpload = {
                            gpayQrPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClear = { gpayQrBase64 = "" },
                    )

                    // Paytm Custom QR Upload
                    QrUploadRow(
                        label = "Paytm QR",
                        qrBase64 = paytmQrBase64,
                        upiId = upiId,
                        uploadTag = "upload_paytm_qr_button",
                        onUpload = {
                            paytmQrPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClear = { paytmQrBase64 = "" },
                    )
                }
            }
        }

        // 3. Google Maps Review URL & Future Cafe Menu Toggle
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = NeonAmber)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GOOGLE MAPS REVIEW LINK",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonAmber,
                        )
                    }
                    OutlinedTextField(
                        value = mapsUrl,
                        onValueChange = { if (it.length <= 500) mapsUrl = it },
                        label = { Text("Google Maps Review URL (https://...)") },
                        placeholder = { Text("https://g.page/r/your-cafe/review") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_maps_url_input"),
                    )
                    OutlinedButton(
                        onClick = {
                            val ok = ImageQrUtils.launchSafeExternalUrl(context, mapsUrl)
                            if (!ok) onShowMessage("Enter a valid https:// Google Maps link to test.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Test Google Maps Review Link")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable Cafe / Food Menu Module",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Marks the modular Cafe tab as open for in-cafe ordering",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = cafeMenuEnabled,
                            onCheckedChange = { cafeMenuEnabled = it },
                            modifier = Modifier.testTag("admin_cafe_menu_switch"),
                        )
                    }
                }
            }
        }

        // Save Settings Primary CTA
        item {
            Button(
                onClick = {
                    val updated = CafeConfig(
                        cafeName = cafeName.trim().ifBlank { "Nexus Arena" },
                        ps5HourlyRate = ps5Rate.toLongOrNull()?.coerceIn(10L, 10000L) ?: cafeConfig.ps5HourlyRate,
                        pcHourlyRate = pcRate.toLongOrNull()?.coerceIn(10L, 10000L) ?: cafeConfig.pcHourlyRate,
                        racingHourlyRate = racingRate.toLongOrNull()?.coerceIn(10L, 10000L) ?: cafeConfig.racingHourlyRate,
                        vrHourlyRate = vrRate.toLongOrNull()?.coerceIn(10L, 10000L) ?: cafeConfig.vrHourlyRate,
                        tekkenCoinPackPrice = tekkenPrice.toLongOrNull()?.coerceIn(1L, 1000L) ?: cafeConfig.tekkenCoinPackPrice,
                        tekkenCoinsPerPack = tekkenCoins.toLongOrNull()?.coerceIn(1L, 100L) ?: cafeConfig.tekkenCoinsPerPack,
                        boardGamePrice = boardPrice.toLongOrNull()?.coerceIn(1L, 1000L) ?: cafeConfig.boardGamePrice,
                        upiId = upiId.trim(),
                        upiPayeeName = upiPayeeName.trim().ifBlank { "Nexus Arena" },
                        gpayQrBase64 = gpayQrBase64,
                        paytmQrBase64 = paytmQrBase64,
                        googleMapsReviewUrl = mapsUrl.trim(),
                        cafeMenuEnabled = cafeMenuEnabled,
                    )
                    onSaveConfig(updated)
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("admin_save_settings_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianBackground,
                ),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSaving) "Saving Settings..." else "Save All Settings",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RateField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(5)
            onChange(digits)
        },
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun QrUploadRow(
    label: String,
    qrBase64: String,
    upiId: String,
    uploadTag: String,
    onUpload: () -> Unit,
    onClear: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.Start),
        )
        UpiQrDisplayBox(
            qrBase64 = qrBase64,
            upiId = upiId,
            label = label,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onUpload,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag(uploadTag),
                border = BorderStroke(1.dp, NeonMagenta),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
            ) {
                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (qrBase64.isBlank()) "Upload QR Image" else "Replace QR")
            }
            if (qrBase64.isNotBlank()) {
                OutlinedButton(
                    onClick = onClear,
                    modifier = Modifier.height(48.dp),
                    border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCrimson),
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove QR")
                }
            }
        }
    }
}

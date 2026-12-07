package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLog
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CafeConfig
import com.example.data.GamingStation
import com.example.data.ImageQrUtils
import com.example.data.PaymentMethod
import com.example.data.StationCategory
import com.example.data.StationStatus
import com.example.data.UiState
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.StationStatusBadge
import com.example.ui.components.categoryAccent
import com.example.ui.components.categoryIcon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceContainer
import com.example.ui.theme.ObsidianSurfaceContainerHigh
import com.example.ui.viewmodel.RevenueSummary

@Composable
fun AdminLiveBookingsTab(
    bookingsState: UiState<List<Booking>>,
    nowEpochMs: Long,
    onApproveBooking: (Booking) -> Unit,
    onCompleteBooking: (Booking) -> Unit,
    onRejectBooking: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var statusFilter by remember { mutableStateOf<BookingStatus?>(null) }

    when (bookingsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonMagenta)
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
                    color = NeonCrimson,
                    textAlign = TextAlign.Center,
                )
            }
        }

        is UiState.Success -> {
            val all = bookingsState.data
            val filtered = remember(all, statusFilter) {
                if (statusFilter == null) all else all.filter { it.parsedBookingStatus == statusFilter }
            }
            val pendingCount = all.count { it.parsedBookingStatus == BookingStatus.PENDING }
            val activeCount = all.count { it.parsedBookingStatus == BookingStatus.ACTIVE }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminStatPill(
                            label = "Pending Approval",
                            value = "$pendingCount",
                            accent = NeonAmber,
                            modifier = Modifier.weight(1f),
                        )
                        AdminStatPill(
                            label = "Live Active",
                            value = "$activeCount",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All (${all.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBackground,
                            ),
                        )
                        FilterChip(
                            selected = statusFilter == BookingStatus.PENDING,
                            onClick = { statusFilter = BookingStatus.PENDING },
                            label = { Text("Pending") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonAmber,
                                selectedLabelColor = ObsidianBackground,
                            ),
                        )
                        FilterChip(
                            selected = statusFilter == BookingStatus.ACTIVE,
                            onClick = { statusFilter = BookingStatus.ACTIVE },
                            label = { Text("Active") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonEmerald,
                                selectedLabelColor = ObsidianBackground,
                            ),
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianSurfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No customer bookings match this filter yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { booking ->
                        AdminBookingCard(
                            booking = booking,
                            nowEpochMs = nowEpochMs,
                            onApprove = { onApproveBooking(booking) },
                            onComplete = { onCompleteBooking(booking) },
                            onReject = { onRejectBooking(booking.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBookingCard(
    booking: Booking,
    nowEpochMs: Long,
    onApprove: () -> Unit,
    onComplete: () -> Unit,
    onReject: () -> Unit,
) {
    val accent = categoryAccent(booking.parsedCategory)
    val remainingMs = (booking.sessionEndEpochMs - nowEpochMs).coerceAtLeast(0L)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = booking.customerEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "₹${booking.amountInr}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NeonEmerald,
                )
            }

            Surface(
                color = ObsidianSurfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${booking.stationCode} • ${booking.slotLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                        )
                        Text(
                            text = "${booking.parsedPaymentMethod.label}" +
                                if (booking.utrReference.isNotBlank()) " • UTR: ${booking.utrReference}" else " • No UTR entered",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookingStatusBadge(status = booking.parsedBookingStatus)
                PaymentStatusBadge(status = booking.parsedPaymentStatus)
            }

            if (booking.parsedBookingStatus == BookingStatus.ACTIVE && remainingMs > 0L) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Countdown: ${ImageQrUtils.formatCountdown(remainingMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
                    )
                }
            }

            when (booking.parsedBookingStatus) {
                BookingStatus.PENDING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onApprove,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("admin_approve_${booking.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonEmerald,
                                contentColor = ObsidianBackground,
                            ),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Approve & Start", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onReject,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp)
                                .testTag("admin_reject_${booking.id}"),
                            border = BorderStroke(1.dp, NeonCrimson),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCrimson),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reject")
                        }
                    }
                }

                BookingStatus.ACTIVE -> {
                    Button(
                        onClick = onComplete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_complete_${booking.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianBackground,
                        ),
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Complete Session & Free Station", fontWeight = FontWeight.Bold)
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
fun AdminStationControlTab(
    stationsState: UiState<List<GamingStation>>,
    nowEpochMs: Long,
    onSetStatus: (GamingStation, StationStatus) -> Unit,
    onExtendTimer: (GamingStation, Long) -> Unit,
    onSeedInventory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stations = (stationsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LIVE STATION CONTROL (${stations.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricCyan,
                )
                OutlinedButton(
                    onClick = onSeedInventory,
                    modifier = Modifier.testTag("admin_sync_stations_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sync Units", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        items(stations, key = { it.id }) { station ->
            val accent = categoryAccent(station.parsedCategory)
            val remainingMs = (station.sessionEndEpochMs - nowEpochMs).coerceAtLeast(0L)

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = categoryIcon(station.parsedCategory),
                                contentDescription = station.code,
                                tint = accent,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${station.code} • ₹${station.hourlyRate}/hr",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = station.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        StationStatusBadge(status = station.parsedStatus)
                    }

                    // Active countdown display
                    Surface(
                        color = ObsidianSurfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "SESSION TIMER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (station.parsedStatus == StationStatus.OCCUPIED && remainingMs > 0L) {
                                    ImageQrUtils.formatCountdown(remainingMs)
                                } else {
                                    "IDLE • 00:00"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (remainingMs > 0L) NeonMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Status switcher row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StationStatus.entries.forEach { st ->
                            val selected = station.parsedStatus == st
                            FilterChip(
                                selected = selected,
                                onClick = { onSetStatus(station, st) },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("station_${station.id}_status_${st.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (st) {
                                        StationStatus.AVAILABLE -> NeonEmerald
                                        StationStatus.OCCUPIED -> NeonMagenta
                                        StationStatus.MAINTENANCE -> NeonAmber
                                    },
                                    selectedLabelColor = ObsidianBackground,
                                ),
                            )
                        }
                    }

                    // Quick timer controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onExtendTimer(station, 30L) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+30m")
                        }
                        OutlinedButton(
                            onClick = { onExtendTimer(station, 60L) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+1 hr")
                        }
                        OutlinedButton(
                            onClick = { onSetStatus(station, StationStatus.AVAILABLE) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonEmerald),
                        ) {
                            Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Free")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminLoggerAndRevenueTab(
    cafeConfig: CafeConfig,
    revenueSummary: RevenueSummary,
    activityLogsState: UiState<List<ActivityLog>>,
    onLogTekkenCoins: (packs: Long, method: PaymentMethod) -> Unit,
    onLogBoardGame: (gameName: String, method: PaymentMethod) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPayMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var showWeeklyBreakdown by remember { mutableStateOf(false) }

    val logs = (activityLogsState as? UiState.Success)?.data.orEmpty()
    val breakdownMap = if (showWeeklyBreakdown) revenueSummary.categoryTotalsWeek else revenueSummary.categoryTotalsToday
    val maxCategoryValue = (breakdownMap.values.maxOrNull() ?: 1L).coerceAtLeast(1L)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Revenue Summary Cards (Daily & Weekly)
        item {
            Text(
                text = "REVENUE SUMMARY",
                style = MaterialTheme.typography.titleSmall,
                color = ElectricCyan,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdminStatPill(
                    label = "Today (${revenueSummary.todayTransactionsCount} txns)",
                    value = "₹${revenueSummary.todayTotalInr}",
                    accent = NeonEmerald,
                    modifier = Modifier.weight(1f),
                )
                AdminStatPill(
                    label = "7-Day (${revenueSummary.weeklyTransactionsCount} txns)",
                    value = "₹${revenueSummary.weeklyTotalInr}",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Category Breakdown Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        Text(
                            text = "Earnings by Category",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !showWeeklyBreakdown,
                                onClick = { showWeeklyBreakdown = false },
                                label = { Text("Today") },
                            )
                            FilterChip(
                                selected = showWeeklyBreakdown,
                                onClick = { showWeeklyBreakdown = true },
                                label = { Text("Weekly") },
                            )
                        }
                    }

                    StationCategory.entries.forEach { cat ->
                        val amount = breakdownMap[cat] ?: 0L
                        val fraction = (amount.toFloat() / maxCategoryValue.toFloat()).coerceIn(0f, 1f)
                        val accent = categoryAccent(cat)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "₹$amount",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ObsidianSurfaceContainerHigh)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (amount > 0L) maxOf(fraction, 0.05f) else 0f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(accent)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Quick Walk-In Counter: Tekken 3 Coins & Carrom/Ludo Logger
        item {
            Text(
                text = "QUICK COIN & BOARD GAME LOGGER",
                style = MaterialTheme.typography.titleSmall,
                color = NeonMagenta,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.GPAY, PaymentMethod.PAYTM).forEach { pm ->
                            FilterChip(
                                selected = selectedPayMethod == pm,
                                onClick = { selectedPayMethod = pm },
                                label = { Text(pm.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBackground,
                                ),
                            )
                        }
                    }

                    // Tekken 3 Coin Pack Buttons
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Token, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tekken 3 Arcade (₹${cafeConfig.tekkenCoinPackPrice} = ${cafeConfig.tekkenCoinsPerPack} Coins)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(1L, 2L, 5L).forEach { packs ->
                            val coins = packs * cafeConfig.tekkenCoinsPerPack
                            val price = packs * cafeConfig.tekkenCoinPackPrice
                            Button(
                                onClick = { onLogTekkenCoins(packs, selectedPayMethod) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("log_tekken_${packs}pack"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonMagenta,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(4.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("+$coins Coins", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("₹$price", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    // Carrom & Ludo Lose to Pay ₹20 Buttons
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Casino, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Board Games • Lose to Pay (₹${cafeConfig.boardGamePrice}/match)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onLogBoardGame("Carrom Board", selectedPayMethod) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("log_carrom_match"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonAmber,
                                contentColor = ObsidianBackground,
                            ),
                        ) {
                            Text("+ Carrom • ₹${cafeConfig.boardGamePrice}", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onLogBoardGame("Ludo", selectedPayMethod) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("log_ludo_match"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianBackground,
                            ),
                        ) {
                            Text("+ Ludo • ₹${cafeConfig.boardGamePrice}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Recent Walk-In Logs
        if (logs.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT COUNTER LOGS (${logs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(logs.take(15), key = { it.id }) { log ->
                Surface(
                    color = ObsidianSurfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.itemLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${log.parsedPaymentMethod.label} • ${log.note}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "+₹${log.amountInr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = ObsidianSurfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

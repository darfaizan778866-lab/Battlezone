package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CafeConfig
import com.example.data.GamingStation
import com.example.data.ImageQrUtils
import com.example.data.StationCategory
import com.example.data.StationStatus
import com.example.data.UiState
import com.example.ui.components.StationStatusBadge
import com.example.ui.components.categoryAccent
import com.example.ui.components.categoryIcon
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceContainer
import com.example.ui.theme.ObsidianSurfaceContainerHigh

@Composable
fun CustomerHomeScreen(
    cafeConfig: CafeConfig,
    stationsState: UiState<List<GamingStation>>,
    nowEpochMs: Long,
    onBookStation: (GamingStation) -> Unit,
    onBuyTekkenCoins: (Long) -> Unit,
    onBookBoardGame: (gameName: String, stationId: String, stationCode: String) -> Unit,
    onOpenGoogleMapsReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf<StationCategory?>(null) }
    var tekkenPackCount by remember { mutableLongStateOf(1L) }

    val stations = (stationsState as? UiState.Success)?.data.orEmpty()
    val availableCount = stations.count { it.parsedStatus == StationStatus.AVAILABLE }
    val filteredStations = remember(stations, selectedCategory) {
        if (selectedCategory == null) stations else stations.filter { it.parsedCategory == selectedCategory }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Hero Banner + Prominent Rate Us on Google Maps CTA
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f)),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_arena_1796624268975),
                            contentDescription = "Gaming Cafe Arena Banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x33070912), Color(0xCC070912), ObsidianSurfaceContainer)
                                    )
                                )
                        )
                        Surface(
                            color = Color(0xCC063820),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "$availableCount/${stations.size.coerceAtLeast(7)} READY NOW",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = cafeConfig.cafeName.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Live slot booking • Instant GPay & Paytm UPI",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan,
                            )
                        }
                    }

                    // Prominent Google Maps Review Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                color = AmberContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = NeonAmber,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Love playing here?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Leave a quick Google Maps review",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenGoogleMapsReview,
                            modifier = Modifier.testTag("home_rate_google_maps_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonAmber,
                                contentColor = Color(0xFF1F1400),
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Rate Us",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // 2. Hardware Station Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LIVE GAMING STATIONS",
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricCyan,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${stations.size})") },
                            modifier = Modifier.testTag("filter_all"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBackground,
                            ),
                        )
                    }
                    val hardwareCats = listOf(
                        StationCategory.PS5,
                        StationCategory.PC,
                        StationCategory.RACING,
                        StationCategory.VR,
                    )
                    items(hardwareCats) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.displayName) },
                            modifier = Modifier.testTag("filter_${cat.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = categoryAccent(cat),
                                selectedLabelColor = ObsidianBackground,
                            ),
                        )
                    }
                }
            }
        }

        // 3. Stations List (Loading / Error / Success)
        when (stationsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stationsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is UiState.Success -> {
                items(filteredStations, key = { it.id }) { station ->
                    StationBookingCard(
                        station = station,
                        nowEpochMs = nowEpochMs,
                        onBookClick = { onBookStation(station) },
                    )
                }
            }
        }

        // 4. Arcade Section: Tekken 3 Coin Pack Tracker (₹10 = 4 Coins)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "ARCADE & BOARD GAMES",
                style = MaterialTheme.typography.titleSmall,
                color = NeonMagenta,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Token,
                                        contentDescription = "Tekken 3 Arcade",
                                        tint = NeonMagenta,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Tekken 3 Arcade",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "₹${cafeConfig.tekkenCoinPackPrice} = ${cafeConfig.tekkenCoinsPerPack} Coins • Classic Cabinet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonMagenta,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Coin Pack Stepper
                        Surface(
                            color = ObsidianSurfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (tekkenPackCount > 1L) tekkenPackCount-- },
                                    modifier = Modifier.testTag("tekken_pack_minus"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Decrease coin packs",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                ) {
                                    Text(
                                        text = "${tekkenPackCount * cafeConfig.tekkenCoinsPerPack} COINS",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan,
                                    )
                                    Text(
                                        text = "$tekkenPackCount Pack${if (tekkenPackCount > 1) "s" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { if (tekkenPackCount < 20L) tekkenPackCount++ },
                                    modifier = Modifier.testTag("tekken_pack_plus"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Increase coin packs",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onBuyTekkenCoins(tekkenPackCount) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("buy_tekken_coins_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonMagenta,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = "Buy • ₹${tekkenPackCount * cafeConfig.tekkenCoinPackPrice}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // 5. Board Games Section: Carrom Board & Ludo ("Lose to Pay" ₹20 / match)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BoardGameCard(
                    title = "Carrom Board",
                    subtitle = "Lose to Pay",
                    priceInr = cafeConfig.boardGamePrice,
                    tag = "book_carrom_button",
                    onClick = { onBookBoardGame("Carrom Board", "board_carrom", "CARROM") },
                    modifier = Modifier.weight(1f),
                )
                BoardGameCard(
                    title = "Ludo Arena",
                    subtitle = "Lose to Pay",
                    priceInr = cafeConfig.boardGamePrice,
                    tag = "book_ludo_button",
                    onClick = { onBookBoardGame("Ludo", "board_ludo", "LUDO") },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StationBookingCard(
    station: GamingStation,
    nowEpochMs: Long,
    onBookClick: () -> Unit,
) {
    val accent = categoryAccent(station.parsedCategory)
    val status = station.parsedStatus
    val remainingMs = (station.sessionEndEpochMs - nowEpochMs).coerceAtLeast(0L)
    val isMaintenance = status == StationStatus.MAINTENANCE

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
        border = BorderStroke(
            width = 1.dp,
            color = if (status == StationStatus.AVAILABLE) accent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIcon(station.parsedCategory),
                                contentDescription = station.code,
                                tint = accent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = station.code,
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StationStatusBadge(status = status)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = station.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (station.specs.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = station.specs,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "₹${station.hourlyRate}/hr",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (status == StationStatus.OCCUPIED && remainingMs > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Active session countdown",
                                tint = NeonMagenta,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ends in ${ImageQrUtils.formatCountdown(remainingMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonMagenta,
                            )
                        }
                    } else if (status == StationStatus.AVAILABLE) {
                        Text(
                            text = "Instant slot available",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonEmerald,
                        )
                    }
                }

                if (status == StationStatus.AVAILABLE) {
                    Button(
                        onClick = onBookClick,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("book_station_${station.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = ObsidianBackground,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Book Slot",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onBookClick,
                        enabled = !isMaintenance,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("prebook_station_${station.id}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = if (isMaintenance) 0.25f else 0.7f)),
                    ) {
                        Text(
                            text = if (isMaintenance) "Offline" else "Pre-Book Next",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardGameCard(
    title: String,
    subtitle: String,
    priceInr: Long,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(0xFF4CC9F0)
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Filled.Casino,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(26.dp),
                )
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "₹$priceInr/match",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NeonAmber,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(tag),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = ObsidianBackground,
                ),
            ) {
                Text("Play Match", fontWeight = FontWeight.Bold)
            }
        }
    }
}

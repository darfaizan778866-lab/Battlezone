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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CafeConfig
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianSurfaceContainer

private data class CafePreviewItem(
    val title: String,
    val description: String,
    val priceHint: String,
    val icon: ImageVector,
)

@Composable
fun CafeMenuPlaceholderScreen(
    cafeConfig: CafeConfig,
    modifier: Modifier = Modifier,
) {
    val previewMenu = listOf(
        CafePreviewItem(
            title = "Nitro Cold Brew & Iced Coffee",
            description = "Barista-crafted chilled caffeine fuel delivered to your bay",
            priceHint = "₹120",
            icon = Icons.Filled.LocalCafe,
        ),
        CafePreviewItem(
            title = "Neon Berry & Citrus Energy Coolers",
            description = "Zero-crash esports hydration drinks & canned energy boosters",
            priceHint = "₹90",
            icon = Icons.Filled.LocalDrink,
        ),
        CafePreviewItem(
            title = "Peri-Peri Loaded Fries & Nachos",
            description = "Clean-finger gaming snacks with molten cheese dip",
            priceHint = "₹140",
            icon = Icons.Filled.Fastfood,
        ),
        CafePreviewItem(
            title = "Squad Fuel Combo (2 Drinks + Platter)",
            description = "Built for FIFA & Tekken tournament nights",
            priceHint = "₹320",
            icon = Icons.Filled.RestaurantMenu,
        ),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(
                    1.dp,
                    if (cafeConfig.cafeMenuEnabled) NeonEmerald.copy(alpha = 0.5f) else NeonAmber.copy(alpha = 0.45f)
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cafe_lounge_1796624269300),
                        contentDescription = "Cafe snack bar lounge preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x22070912), Color(0xDD070912), ObsidianSurfaceContainer)
                                )
                            )
                    )
                    Surface(
                        color = if (cafeConfig.cafeMenuEnabled) EmeraldContainer else AmberContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (cafeConfig.cafeMenuEnabled) NeonEmerald else NeonAmber
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                    ) {
                        Text(
                            text = if (cafeConfig.cafeMenuEnabled) "IN-CAFE COUNTER MENU OPEN" else "COMING SOON • MODULAR ADD-ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cafeConfig.cafeMenuEnabled) NeonEmerald else NeonAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "CAFE & FOOD MENU",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (cafeConfig.cafeMenuEnabled) {
                                "Order directly at the snack counter during your session!"
                            } else {
                                "Future-ready kitchen module — owner can activate anytime in Admin Settings."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "UPCOMING MENU PREVIEW",
                style = MaterialTheme.typography.titleSmall,
                color = ElectricCyan,
            )
        }

        items(previewMenu) { item ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = ElectricCyan,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.priceHint,
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonAmber,
                    )
                }
            }
        }
    }
}

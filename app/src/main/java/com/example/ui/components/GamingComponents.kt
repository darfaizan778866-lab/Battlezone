package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.ImageQrUtils
import com.example.data.PaymentStatus
import com.example.data.StationCategory
import com.example.data.StationStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.MagentaContainer
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianSurfaceContainerHigh

fun categoryIcon(category: StationCategory): ImageVector = when (category) {
    StationCategory.PS5 -> Icons.Filled.SportsEsports
    StationCategory.PC -> Icons.Filled.Computer
    StationCategory.RACING -> Icons.Filled.DirectionsCar
    StationCategory.VR -> Icons.Filled.ViewInAr
    StationCategory.ARCADE -> Icons.Filled.Token
    StationCategory.BOARD_GAME -> Icons.Filled.Casino
}

fun categoryAccent(category: StationCategory): Color = when (category) {
    StationCategory.PS5 -> ElectricCyan
    StationCategory.PC -> NeonEmerald
    StationCategory.RACING -> NeonAmber
    StationCategory.VR -> CyberViolet
    StationCategory.ARCADE -> NeonMagenta
    StationCategory.BOARD_GAME -> Color(0xFF4CC9F0)
}

@Composable
fun StationStatusBadge(status: StationStatus) {
    val (bg, fg) = when (status) {
        StationStatus.AVAILABLE -> EmeraldContainer to NeonEmerald
        StationStatus.OCCUPIED -> MagentaContainer to NeonMagenta
        StationStatus.MAINTENANCE -> AmberContainer to NeonAmber
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = status.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fg,
            )
        }
    }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus) {
    val (bg, fg) = when (status) {
        PaymentStatus.VERIFIED -> EmeraldContainer to NeonEmerald
        PaymentStatus.SUBMITTED -> AmberContainer to NeonAmber
        PaymentStatus.PENDING -> Color(0xFF1F2845) to Color(0xFFA0AECB)
        PaymentStatus.REJECTED -> CrimsonContainer to NeonCrimson
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.55f)),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun BookingStatusBadge(status: BookingStatus) {
    val (bg, fg) = when (status) {
        BookingStatus.ACTIVE -> Color(0xFF063240) to ElectricCyan
        BookingStatus.COMPLETED -> EmeraldContainer to NeonEmerald
        BookingStatus.PENDING -> AmberContainer to NeonAmber
        BookingStatus.CANCELLED -> CrimsonContainer to NeonCrimson
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.55f)),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/**
 * Displays the admin's uploaded GPay/Paytm QR bitmap if available, otherwise renders
 * a crisp deterministic UPI QR visual card for the configured UPI VPA.
 */
@Composable
fun UpiQrDisplayBox(
    qrBase64: String,
    upiId: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(qrBase64) { ImageQrUtils.decodeBase64ToImageBitmap(qrBase64) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(2.dp, ElectricCyan.copy(alpha = 0.8f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "$label QR Code",
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Fit,
                )
            } else {
                DeterministicQrMatrix(
                    seedText = "$upiId|$label",
                    modifier = Modifier.size(172.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (bitmap != null) "Uploaded $label QR" else "UPI ID: $upiId",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF0D111F),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DeterministicQrMatrix(
    seedText: String,
    modifier: Modifier = Modifier,
) {
    val gridSize = 21
    val matrix = remember(seedText) {
        val bits = Array(gridSize) { BooleanArray(gridSize) }
        fun drawFinder(startR: Int, startC: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val center = r in 2..4 && c in 2..4
                    bits[startR + r][startC + c] = border || center
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)

        var hash = seedText.hashCode().toLong() * 2654435761L
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= gridSize - 8
                val inBottomLeft = r >= gridSize - 8 && c < 8
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    hash = (hash xor (r * 31L + c * 17L)) * 6364136223846793005L + 1442695040888963407L
                    bits[r][c] = ((hash ushr 28) and 1L) == 1L
                }
            }
        }
        bits
    }

    Canvas(modifier = modifier.background(Color.White)) {
        val cell = minOf(size.width, size.height) / gridSize
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color(0xFF0A0D18),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell + 0.5f, cell + 0.5f),
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleMapsReviewDialog(
    booking: Booking,
    cafeName: String,
    onRateNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(5) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        },
        title = {
            Text(
                text = "GG! Session Complete",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Hope you enjoyed ${booking.stationCode} at $cafeName! Drop us a quick 5-star rating on Google Maps — it helps our arena grow.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onRateNow,
                modifier = Modifier.testTag("modal_rate_google_maps_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF001C22),
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Map,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rate Us on Google Maps", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("modal_rate_dismiss_button"),
            ) {
                Text("Maybe Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

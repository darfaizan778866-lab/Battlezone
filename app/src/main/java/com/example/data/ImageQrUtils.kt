package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageQrUtils {

    /**
     * Compresses an admin-picked QR image from Android Photo Picker into a compact
     * Base64 JPEG (<= 140KB) so it syncs reliably in Firestore cafe_config/main.
     */
    fun encodeQrUriToBase64(context: Context, uri: Uri): Result<String> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to read selected image")
        val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: error("Selected file is not a valid image")

        val maxDim = 380
        val scale = if (original.width > maxDim || original.height > maxDim) {
            maxDim.toFloat() / max(original.width, original.height).toFloat()
        } else {
            1f
        }
        val targetW = (original.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (original.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }

        val out = ByteArrayOutputStream()
        var quality = 82
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        while (out.size() > 105_000 && quality > 35) {
            out.reset()
            quality -= 12
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        if (scaled !== original) {
            scaled.recycle()
        }
        original.recycle()

        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        require(encoded.length <= 155_000) { "QR image is too large; choose a smaller screenshot." }
        encoded
    }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    /**
     * Builds a standards-compliant NPCI UPI deep link URI (`upi://pay?...`).
     */
    fun buildUpiPayUri(
        upiId: String,
        payeeName: String,
        amountInr: Long,
        transactionNote: String,
    ): Uri {
        val sanitizedUpi = upiId.trim()
        val sanitizedName = payeeName.trim().ifBlank { "Nexus Arena" }
        val sanitizedNote = transactionNote.trim().take(50)
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", sanitizedUpi)
            .appendQueryParameter("pn", sanitizedName)
            .appendQueryParameter("am", amountInr.toString())
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", sanitizedNote)
            .build()
    }

    /**
     * Launches a UPI deep link targeting GPay, Paytm, or the system UPI chooser.
     * Returns true if an app handled the intent, false if no UPI app is installed.
     */
    fun launchUpiPayment(
        context: Context,
        upiId: String,
        payeeName: String,
        amountInr: Long,
        transactionNote: String,
        preferredApp: PaymentMethod,
    ): Boolean {
        if (upiId.isBlank()) return false
        val uri = buildUpiPayUri(upiId, payeeName, amountInr, transactionNote)

        val preferredPackage = when (preferredApp) {
            PaymentMethod.GPAY -> "com.google.android.apps.nbu.paisa.user"
            PaymentMethod.PAYTM -> "net.one97.paytm"
            else -> null
        }

        if (preferredPackage != null) {
            val targeted = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(preferredPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (targeted.resolveActivity(context.packageManager) != null) {
                context.startActivity(targeted)
                return true
            }
        }

        val generic = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (generic.resolveActivity(context.packageManager) != null) {
            context.startActivity(Intent.createChooser(generic, "Pay with UPI"))
            true
        } else {
            false
        }
    }

    /**
     * Safely validates and opens a Google Maps Review URL (only https/http permitted).
     */
    fun launchSafeExternalUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") return false
        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun formatCountdown(remainingMs: Long): String {
        if (remainingMs <= 0L) return "00:00:00"
        val totalSeconds = remainingMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }
}

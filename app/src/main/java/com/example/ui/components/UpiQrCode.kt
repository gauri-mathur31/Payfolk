package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.TextMuted
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File

fun generateUpiQrBitmap(
    upiId: String,
    payeeName: String,
    sizePx: Int = 512
): ImageBitmap? {
    val cleanUpi = upiId.trim()
    if (cleanUpi.isEmpty()) return null
    return runCatching {
        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", payeeName.trim())
            .appendQueryParameter("cu", "INR")
            .build()
            .toString()

        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(uri, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        val darkColor = 0xFF172220.toInt()
        val lightColor = 0xFFFFFFFF.toInt()
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }.asImageBitmap()
    }.getOrNull()
}

@Composable
fun MemberQrImage(
    qrImagePath: String?,
    upiId: String,
    payeeName: String,
    modifier: Modifier = Modifier
) {
    val hasUploadedFile = !qrImagePath.isNullOrBlank() && File(qrImagePath).exists()
    val generatedQr = remember(upiId, payeeName) {
        if (hasUploadedFile) null else generateUpiQrBitmap(upiId, payeeName)
    }

    Box(
        modifier = modifier.background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        when {
            hasUploadedFile -> {
                AsyncImage(
                    model = File(qrImagePath!!),
                    contentDescription = "Uploaded UPI QR code for $payeeName",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            generatedQr != null -> {
                Image(
                    bitmap = generatedQr,
                    contentDescription = "UPI QR code for $upiId",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "No QR code available",
                    tint = TextMuted,
                    modifier = Modifier.fillMaxSize(0.6f)
                )
            }
        }
    }
}

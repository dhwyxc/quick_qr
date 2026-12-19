package com.example.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface QrImportResult {
    data class Success(val parsed: ParsedVietQrAccount) : QrImportResult
    data object NotVietQr : QrImportResult
    data object NoQrFound : QrImportResult
}

object QrImageDecoder {
    private const val MAX_DIMENSION_PX = 1400

    suspend fun decodeVietQrFromUri(context: Context, uri: Uri): QrImportResult =
        withContext(Dispatchers.Default) {
            val bitmap = decodeSampledBitmap(context, uri) ?: return@withContext QrImportResult.NoQrFound
            try {
                val rawQrText = decodeQrFromBitmapWithFallbacks(bitmap)
                    ?: return@withContext QrImportResult.NoQrFound
                val parsed = VietQrPayloadParser.parse(rawQrText)
                    ?: return@withContext QrImportResult.NotVietQr
                QrImportResult.Success(parsed)
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }

    private fun decodeSampledBitmap(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) return null

            var sampleSize = 1
            while (srcWidth / sampleSize > MAX_DIMENSION_PX || srcHeight / sampleSize > MAX_DIMENSION_PX) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        }.getOrNull()
    }

    private fun decodeQrFromBitmapWithFallbacks(bitmap: Bitmap): String? {
        decodeSingleBitmap(bitmap)?.let { return it }

        // Fallback: crop center region for tall banking app screenshots where QR is centered
        val w = bitmap.width
        val h = bitmap.height
        if (w > 240 && h > 240) {
            val cropSize = minOf(w, h)
            val left = (w - cropSize) / 2
            val top = ((h - cropSize) * 0.42f).toInt().coerceIn(0, h - cropSize)
            val cropped = Bitmap.createBitmap(bitmap, left, top, cropSize, cropSize)
            try {
                decodeSingleBitmap(cropped)?.let { return it }
            } finally {
                if (!cropped.isRecycled) cropped.recycle()
            }
        }
        return null
    }

    private fun decodeSingleBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        return runCatching {
            MultiFormatReader().decode(binaryBitmap, hints).text
        }.getOrNull()
    }
}

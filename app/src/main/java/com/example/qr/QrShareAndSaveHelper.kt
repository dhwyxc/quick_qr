package com.example.qr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object QrShareAndSaveHelper {

    fun shareQrCard(
        context: Context,
        cardBitmap: Bitmap,
        bankShortName: String,
        amountVnd: Long
    ): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
            val safeBank = bankShortName.replace(Regex("[^A-Za-z0-9]"), "")
            val fileName = "VietQR_${safeBank}_${System.currentTimeMillis()}.png"
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareText = buildString {
                append("Mã VietQR $bankShortName")
                if (amountVnd > 0L) {
                    append(" - ${VndFormatter.formatCurrency(amountVnd)}")
                }
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Chia sẻ mã VietQR").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun saveQrCardToGallery(
        context: Context,
        cardBitmap: Bitmap,
        bankShortName: String
    ): Boolean {
        return runCatching {
            val safeBank = bankShortName.replace(Regex("[^A-Za-z0-9]"), "")
            val displayName = "VietQR_${safeBank}_${System.currentTimeMillis()}.png"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/QR Nhanh"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return false
            resolver.openOutputStream(uri)?.use { stream ->
                if (!cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    return false
                }
            } ?: return false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val updateValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, updateValues, null, null)
            }
            true
        }.getOrDefault(false)
    }
}

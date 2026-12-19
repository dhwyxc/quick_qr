package com.example.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrBitmapRenderer {
    /**
     * Generates a crisp black-on-white QR code Bitmap with clean quiet zone for bank cameras.
     */
    fun generateQrBitmap(payload: String, sizePx: Int = 720): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    /**
     * Renders a minimalist Graphite & Pure White VietQR receipt card PNG embedding the
     * official bank logo (when available) for sharing or saving to Gallery.
     */
    fun renderShareableQrCardBitmap(
        bankShortName: String,
        accountNumber: String,
        accountHolder: String,
        amountVnd: Long,
        transferNote: String,
        qrPayload: String,
        bankLogoBitmap: Bitmap? = null
    ): Bitmap {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Neutral cool-white canvas
        canvas.drawColor(Color.parseColor("#F7F8FA"))

        // Elevated crisp white card
        val cardRect = RectF(64f, 64f, width - 64f, height - 64f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(26f, 0f, 10f, Color.argb(24, 15, 23, 42))
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E4E7EC")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        // Top section: Official Bank Logo (or neutral Graphite bank title fallback)
        var qrTop = 276f
        if (bankLogoBitmap != null && !bankLogoBitmap.isRecycled && bankLogoBitmap.width > 0) {
            val maxLogoW = 460f
            val maxLogoH = 120f
            val scale = minOf(maxLogoW / bankLogoBitmap.width, maxLogoH / bankLogoBitmap.height)
            val drawW = bankLogoBitmap.width * scale
            val drawH = bankLogoBitmap.height * scale
            val left = (width - drawW) / 2f
            val top = 112f + (maxLogoH - drawH) / 2f
            val destRect = RectF(left, top, left + drawW, top + drawH)
            canvas.drawBitmap(bankLogoBitmap, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            qrTop = 292f
        } else {
            val bankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#181D27")
                textSize = 54f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(bankShortName.uppercase(), width / 2f, 178f, bankPaint)
        }

        // Subtle VietQR • NAPAS 247 divider pill
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#667085")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("VIETQR  •  NAPAS 247", width / 2f, qrTop - 32f, subHeaderPaint)

        // QR Frame & Bitmap
        val qrSize = 660
        val qrLeft = (width - qrSize) / 2f
        val qrFrameRect = RectF(qrLeft - 24f, qrTop - 16f, qrLeft + qrSize + 24f, qrTop + qrSize + 32f)
        canvas.drawRoundRect(qrFrameRect, 32f, 32f, borderPaint)

        val qrBitmap = generateQrBitmap(qrPayload, qrSize)
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop + 8f, null)

        // Amount text in deep executive Graphite
        val amountY = qrTop + qrSize + 114f
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181D27")
            textSize = if (amountVnd > 0L) 66f else 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val amountLabel = if (amountVnd > 0L) {
            VndFormatter.formatCurrency(amountVnd)
        } else {
            "Mã VietQR tĩnh"
        }
        canvas.drawText(amountLabel, width / 2f, amountY, amountPaint)

        // Account holder & Account number
        var cursorY = amountY + 66f
        if (accountHolder.isNotBlank()) {
            val holderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#181D27")
                textSize = 38f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(accountHolder.uppercase(), width / 2f, cursorY, holderPaint)
            cursorY += 52f
        }

        val accountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475467")
            textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "$bankShortName  •  ${VndFormatter.maskAccountForDisplay(accountNumber)}",
            width / 2f,
            cursorY,
            accountPaint
        )
        cursorY += 54f

        if (transferNote.isNotBlank()) {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#667085")
                textSize = 31f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val displayNote = if (transferNote.length > 40) "${transferNote.take(37)}..." else transferNote
            canvas.drawText("Nội dung: $displayNote", width / 2f, cursorY, notePaint)
        }

        // Subtle footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#98A2B3")
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Tạo nhanh bởi QR Nhanh", width / 2f, height - 102f, footerPaint)

        return bitmap
    }
}

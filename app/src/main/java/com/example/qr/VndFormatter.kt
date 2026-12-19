package com.example.qr

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object VndFormatter {
    private val groupFormatter: DecimalFormat
        get() {
            val symbols = DecimalFormatSymbols(Locale("vi", "VN")).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            return DecimalFormat("#,###", symbols)
        }

    fun formatDigits(amountVnd: Long): String {
        if (amountVnd <= 0L) return "0"
        return groupFormatter.format(amountVnd)
    }

    fun formatCurrency(amountVnd: Long): String {
        return "${formatDigits(amountVnd)} ₫"
    }

    fun formatShortChip(amountVnd: Long): String {
        return when {
            amountVnd >= 1_000_000L && amountVnd % 1_000_000L == 0L -> "${amountVnd / 1_000_000L}tr"
            amountVnd >= 1_000L && amountVnd % 1_000L == 0L -> "${amountVnd / 1_000L}k"
            else -> formatDigits(amountVnd)
        }
    }

    fun formatTimestamp(epochMillis: Long): String {
        val formatter = SimpleDateFormat("HH:mm • dd/MM", Locale("vi", "VN"))
        return formatter.format(Date(epochMillis))
    }

    fun maskAccountForDisplay(accountNumber: String): String {
        val clean = accountNumber.trim()
        if (clean.length <= 4) return clean
        return clean.chunked(4).joinToString(" ")
    }
}

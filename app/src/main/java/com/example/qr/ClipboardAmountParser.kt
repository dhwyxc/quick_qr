package com.example.qr

import kotlin.math.roundToLong

object ClipboardAmountParser {
    private const val MIN_VND = 1_000L
    private const val MAX_VND = 999_999_999L

    /**
     * Extracts a plausible VND amount from Vietnamese clipboard snippets such as:
     * "150.000", "250,000đ", "50k", "1tr2", "1.5tr", "2 triệu", "500000 VND".
     * Returns null if the text looks like a URL, phone number, or invalid amount.
     */
    fun parseAmountVnd(rawText: String?): Long? {
        val text = rawText?.trim() ?: return null
        if (text.isEmpty() || text.length > 80) return null
        if (text.contains("http://", ignoreCase = true) || text.contains("https://", ignoreCase = true)) {
            return null
        }

        val normalized = text.lowercase()
            .replace("vnđ", "vnd")
            .replace("đ", "d")
            .trim()

        // Pattern 1a: "1.5tr", "1,2 triệu", "2.5 trieu"
        val millionDecimal = Regex("""\b(\d{1,3}[.,]\d{1,2})\s*(?:tr|triệu|trieu)\b""")
        millionDecimal.find(normalized)?.let { match ->
            val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@let
            val total = (value * 1_000_000.0).roundToLong()
            if (total in MIN_VND..MAX_VND) return total
        }

        // Pattern 1b: "1tr2", "2tr50", "2 triệu"
        val millionCompact = Regex("""\b(\d{1,3})\s*(?:tr|triệu|trieu)\s*(\d{1,3})?\b""")
        millionCompact.find(normalized)?.let { match ->
            val whole = match.groupValues[1].toLongOrNull() ?: return@let
            val fracStr = match.groupValues[2]
            val fraction = when (fracStr.length) {
                0 -> 0L
                1 -> fracStr.toLong() * 100_000L
                2 -> fracStr.toLong() * 10_000L
                3 -> fracStr.toLong() * 1_000L
                else -> 0L
            }
            val total = whole * 1_000_000L + fraction
            if (total in MIN_VND..MAX_VND) return total
        }

        // Pattern 2: "50k", "125k", "1.5k", "250 nghìn"
        val thousandRegex = Regex("""\b(\d{1,6}(?:[.,]\d{1,2})?)\s*(?:k|nghin|nghìn|ngan|ngàn)\b""")
        thousandRegex.find(normalized)?.let { match ->
            val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@let
            val total = (value * 1_000.0).roundToLong()
            if (total in MIN_VND..MAX_VND) return total
        }

        // Pattern 3: Grouped thousands like "150.000", "1,250,000", "250 000đ"
        val groupedRegex = Regex("""\b(\d{1,3}(?:[.,\s]\d{3})+)(?:\s*(?:d|vnd|₫))?\b""")
        groupedRegex.find(normalized)?.let { match ->
            val digitsOnly = match.groupValues[1].filter { it.isDigit() }
            val total = digitsOnly.toLongOrNull() ?: return@let
            if (total in MIN_VND..MAX_VND) return total
        }

        // Pattern 4: Plain integer digits (reject leading-zero phone/account numbers)
        val plainRegex = Regex("""^(?:số tiền[:\s]*)?(\d{4,9})(?:\s*(?:d|vnd|₫))?$""")
        plainRegex.find(normalized)?.let { match ->
            val digits = match.groupValues[1]
            if (digits.startsWith("0")) return null
            val total = digits.toLongOrNull() ?: return null
            if (total in MIN_VND..MAX_VND) return total
        }

        return null
    }
}

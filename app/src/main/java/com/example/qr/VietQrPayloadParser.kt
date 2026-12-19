package com.example.qr

data class ParsedVietQrAccount(
    val bankBin: String,
    val accountNumber: String,
    val accountHolder: String = ""
)

/**
 * Offline EMVCo / NAPAS 247 TLV parser for extracting Bank BIN, Account Number,
 * and optional Merchant/Holder Name from any existing VietQR or MoMo VietQR image.
 */
object VietQrPayloadParser {
    private const val NAPAS_GUID = "A000000727"

    fun parse(payload: String): ParsedVietQrAccount? {
        val trimmed = payload.trim()
        if (trimmed.length < 24) return null

        val topTags = parseTlvMap(trimmed)
        if (topTags.isEmpty()) return null

        // Tag 38 holds NAPAS 247 Merchant Account Information
        val napasRaw = topTags["38"] ?: return null
        val napasTags = parseTlvMap(napasRaw)

        val guid = napasTags["00"]?.uppercase() ?: return null
        if (guid != NAPAS_GUID) return null

        val beneficiaryRaw = napasTags["01"] ?: return null
        val beneficiaryTags = parseTlvMap(beneficiaryRaw)

        val bin = beneficiaryTags["00"]?.filter { it.isDigit() } ?: return null
        val accountNo = beneficiaryTags["01"]?.trim() ?: return null

        if (bin.length != 6 || accountNo.length !in 4..19) return null

        // Optional Tag 59 (Merchant Name) if present in the source QR
        val merchantName = topTags["59"]?.trim().orEmpty()

        return ParsedVietQrAccount(
            bankBin = bin,
            accountNumber = accountNo,
            accountHolder = merchantName
        )
    }

    internal fun parseTlvMap(raw: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        var cursor = 0
        while (cursor + 4 <= raw.length) {
            val tag = raw.substring(cursor, cursor + 2)
            val lengthStr = raw.substring(cursor + 2, cursor + 4)
            val length = lengthStr.toIntOrNull() ?: break
            val valueStart = cursor + 4
            val valueEnd = valueStart + length
            if (length < 0 || valueEnd > raw.length) break
            result[tag] = raw.substring(valueStart, valueEnd)
            cursor = valueEnd
        }
        return result
    }
}

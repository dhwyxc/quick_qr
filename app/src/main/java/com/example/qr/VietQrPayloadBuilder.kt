package com.example.qr

import java.text.Normalizer
import java.util.Locale

object VietQrPayloadBuilder {
    private const val NAPAS_GUID = "A000000727"
    private const val SERVICE_ACCOUNT_TRANSFER = "QRIBFTTA"
    private const val CURRENCY_VND = "704"
    private const val COUNTRY_VN = "VN"

    /**
     * Generates a standards-compliant EMVCo / NAPAS 247 VietQR payload string.
     * Supports both static (amountVnd == 0) and dynamic (amountVnd > 0) QR codes.
     */
    fun buildPayload(
        bankBin: String,
        accountNumber: String,
        amountVnd: Long = 0L,
        transferNote: String = ""
    ): String {
        val cleanBin = bankBin.filter { it.isDigit() }.take(6)
        val cleanAccount = accountNumber.trim().replace(" ", "").take(19)
        require(cleanBin.length == 6) { "Bank BIN must be exactly 6 digits" }
        require(cleanAccount.isNotEmpty()) { "Account number cannot be empty" }

        val initiationMethod = if (amountVnd > 0L) "12" else "11"

        // Tag 38 -> Sub-tag 01: Beneficiary Organization (00 = BIN, 01 = Account Number)
        val beneficiaryOrg = tlv("00", cleanBin) + tlv("01", cleanAccount)

        // Tag 38: Merchant Account Information (NAPAS 247)
        val napasMerchantInfo =
            tlv("00", NAPAS_GUID) +
                tlv("01", beneficiaryOrg) +
                tlv("02", SERVICE_ACCOUNT_TRANSFER)

        val builder = StringBuilder()
        builder.append(tlv("00", "01"))
        builder.append(tlv("01", initiationMethod))
        builder.append(tlv("38", napasMerchantInfo))
        builder.append(tlv("53", CURRENCY_VND))
        if (amountVnd > 0L) {
            builder.append(tlv("54", amountVnd.toString()))
        }
        builder.append(tlv("58", COUNTRY_VN))

        val sanitizedNote = sanitizeVietnameseNote(transferNote)
        if (sanitizedNote.isNotEmpty()) {
            val additionalData = tlv("08", sanitizedNote)
            builder.append(tlv("62", additionalData))
        }

        // Tag 63: CRC16-CCITT-FALSE computed over payload including "6304"
        builder.append("6304")
        val crc = computeCrc16CcittFalse(builder.toString())
        builder.append(crc)

        return builder.toString()
    }

    /**
     * Converts Vietnamese diacritics into clean ASCII suitable for NAPAS Tag 62-08.
     */
    fun sanitizeVietnameseNote(raw: String, maxLength: Int = 50): String {
        if (raw.isBlank()) return ""
        val replacedD = raw.replace('đ', 'd').replace('Đ', 'D')
        val normalized = Normalizer.normalize(replacedD, Normalizer.Form.NFD)
        val withoutDiacritics = normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        val asciiSafe = withoutDiacritics
            .replace(Regex("[^A-Za-z0-9 .,_/-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return asciiSafe.take(maxLength)
    }

    internal fun computeCrc16CcittFalse(input: String): String {
        var crc = 0xFFFF
        val bytes = input.toByteArray(Charsets.UTF_8)
        for (byte in bytes) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return String.format(Locale.US, "%04X", crc and 0xFFFF)
    }

    private fun tlv(tag: String, value: String): String {
        val length = String.format(Locale.US, "%02d", value.length)
        return "$tag$length$value"
    }
}

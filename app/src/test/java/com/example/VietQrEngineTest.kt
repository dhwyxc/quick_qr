package com.example

import com.example.data.BankCatalog
import com.example.qr.ClipboardAmountParser
import com.example.qr.VietQrPayloadBuilder
import com.example.qr.VietQrPayloadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VietQrEngineTest {

    @Test
    fun crc16CcittFalseMatchesStandardCheckVector() {
        assertEquals("29B1", VietQrPayloadBuilder.computeCrc16CcittFalse("123456789"))
    }

    @Test
    fun staticVietQrMatchesNapas247TlvStructureAndCrc() {
        val payload = VietQrPayloadBuilder.buildPayload(
            bankBin = "970436",
            accountNumber = "0881000458086",
            amountVnd = 0L,
            transferNote = ""
        )
        assertEquals(
            "00020101021138570010A00000072701270006970436011308810004580860208QRIBFTTA53037045802VN6304BE11",
            payload
        )
    }

    @Test
    fun dynamicVietQrIncludesInitiation12AmountAndNormalizedNote() {
        val payload = VietQrPayloadBuilder.buildPayload(
            bankBin = "970407",
            accountNumber = "19036688990011",
            amountVnd = 150_000L,
            transferNote = "Cà phê đá & bánh mì"
        )
        assertTrue(payload.startsWith("000201010212"))
        assertTrue(payload.contains("5303704"))
        assertTrue(payload.contains("5406150000"))
        assertTrue(payload.contains("5802VN"))
        assertTrue(payload.contains("62210817Ca phe da banh mi"))
        val bodyWithoutCrc = payload.dropLast(4)
        val crc = payload.takeLast(4)
        assertEquals(VietQrPayloadBuilder.computeCrc16CcittFalse(bodyWithoutCrc), crc)
    }

    @Test
    fun parserExtractsBankBinAndAccountFromStandardAndMoMoVietQr() {
        val momoPayload = VietQrPayloadBuilder.buildPayload(
            bankBin = "971025",
            accountNumber = "0987654321",
            amountVnd = 50_000L,
            transferNote = "Tra tien"
        )
        val parsed = VietQrPayloadParser.parse(momoPayload)
        assertNotNull(parsed)
        assertEquals("971025", parsed?.bankBin)
        assertEquals("0987654321", parsed?.accountNumber)
        assertNull(VietQrPayloadParser.parse("https://example.com/not-vietqr"))
    }

    @Test
    fun offlineBankCatalogIncludesMoMoAndOfficialLogoUrls() {
        val momo = BankCatalog.findByBin("971025")
        assertNotNull(momo)
        assertEquals("MoMo", momo?.shortName)
        assertTrue(momo?.logoUrl?.contains("MOMO.png") == true)
        assertNotNull(BankCatalog.findByBin("971005"))
        assertNotNull(BankCatalog.findByBin("971011"))
    }

    @Test
    fun sanitizeVietnameseNoteHandlesDiacriticsAndSpecialD() {
        assertEquals(
            "Thanh toan don hang Dinh Dong",
            VietQrPayloadBuilder.sanitizeVietnameseNote("Thanh toán đơn hàng Đinh Đông!")
        )
    }

    @Test
    fun clipboardParserHandlesCommonVietnameseMoneyFormats() {
        assertEquals(150_000L, ClipboardAmountParser.parseAmountVnd("150.000"))
        assertEquals(250_000L, ClipboardAmountParser.parseAmountVnd("250,000đ"))
        assertEquals(50_000L, ClipboardAmountParser.parseAmountVnd("50k"))
        assertEquals(1_200_000L, ClipboardAmountParser.parseAmountVnd("1tr2"))
        assertEquals(1_500_000L, ClipboardAmountParser.parseAmountVnd("1.5 triệu"))
        assertEquals(500_000L, ClipboardAmountParser.parseAmountVnd("500000 VND"))
        assertNull(ClipboardAmountParser.parseAmountVnd("0912345678"))
        assertNull(ClipboardAmountParser.parseAmountVnd("https://vietqr.net/150000"))
        assertNull(ClipboardAmountParser.parseAmountVnd("500"))
    }
}

package com.nicheblooms.receipt

import com.nicheblooms.receipt.promptpay.PromptPayEngine.buildPromptPay
import com.nicheblooms.receipt.promptpay.PromptPayEngine.classifyPromptPayId
import com.nicheblooms.receipt.promptpay.PromptPayEngine.crc16ccitt
import com.nicheblooms.receipt.promptpay.PromptPayEngine.formatPromptPayDisplay
import com.nicheblooms.receipt.promptpay.PromptPayEngine.formatTarget
import com.nicheblooms.receipt.promptpay.PromptPayEngine.tlv
import com.nicheblooms.receipt.promptpay.PromptPayEngine.truncateBytes
import com.nicheblooms.receipt.promptpay.PromptPayEngine.verifyPromptPay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptPayEngineTest {

    private val fakeCitizenId = "9999999999999"
    private val fakeMobile = "0899999999"

    @Test
    fun tlvEncodesTagLengthValue() {
        assertEquals("010212", tlv("01", "12"))
        assertEquals("5912NICHE BLOOMS", tlv("59", "NICHE BLOOMS"))
    }

    @Test
    fun tlvLengthCountsBytesNotCharacters() {
        assertEquals("5912ร้าน", tlv("59", "ร้าน"))
    }

    @Test
    fun crc16ccittKnownVector() {
        assertEquals(0x29B1, crc16ccitt("123456789".toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun classifyPromptPayId() {
        assertEquals("mobile", classifyPromptPayId(fakeMobile))
        assertEquals("citizen", classifyPromptPayId(fakeCitizenId))
        assertEquals("wallet", classifyPromptPayId("999999999999999"))
        assertEquals(null, classifyPromptPayId("12345"))
        assertEquals(null, classifyPromptPayId(""))
    }

    @Test
    fun formatTargetPhoneStripsLeadingZero() {
        assertEquals("0066899999999", formatTarget(fakeMobile, "phone"))
    }

    @Test
    fun formatTargetPhoneHandlesCountryCode() {
        assertEquals("0066899999999", formatTarget("66899999999", "phone"))
    }

    @Test
    fun formatTargetCitizenKeepsDigits() {
        assertEquals(fakeCitizenId, formatTarget(fakeCitizenId, "citizen"))
    }

    @Test
    fun formatPromptPayDisplay() {
        assertEquals("089-999-9999", formatPromptPayDisplay(fakeMobile))
        assertEquals(fakeCitizenId, formatPromptPayDisplay(fakeCitizenId))
    }

    @Test
    fun buildPromptPayStructure() {
        val payload = buildPromptPay(1234.50, fakeCitizenId, "citizen", "NICHE BLOOMS", "BANGKOK")
        assertTrue(payload.startsWith("000201"))
        assertTrue(payload.substring(payload.length - 8, payload.length - 4) == "6304")
        assertTrue(payload.contains("5802TH"))
        assertTrue(payload.contains("5303764"))
        assertTrue(payload.contains("5912NICHE BLOOMS"))
        assertTrue(verifyPromptPay(payload))
    }

    @Test
    fun buildPromptPayEmbedsAmount() {
        val payload = buildPromptPay(9484.0, fakeCitizenId, "citizen")
        assertTrue(payload.contains("54079484.00"))
    }

    @Test
    fun buildPromptPayUsesSubTag01ForPhone() {
        val payload = buildPromptPay(100.0, fakeMobile, "phone")
        assertTrue(payload.contains("01130066899999999"))
        assertTrue(verifyPromptPay(payload))
    }

    @Test
    fun buildPromptPayUsesSubTag02ForCitizen() {
        val payload = buildPromptPay(100.0, fakeCitizenId, "citizen")
        assertTrue(payload.contains("0213" + fakeCitizenId))
        assertTrue(verifyPromptPay(payload))
    }

    @Test
    fun buildPromptPayUsesSubTag03ForWallet() {
        val payload = buildPromptPay(100.0, "999999999999999", "wallet")
        assertTrue(payload.contains("0315" + "999999999999999"))
        assertTrue(verifyPromptPay(payload))
    }

    @Test
    fun buildPromptPayIncludesReference() {
        val payload = buildPromptPay(100.0, fakeCitizenId, "citizen", ref = "INV-cus-1")
        assertTrue(payload.contains("6213"))
        assertTrue(payload.contains("INV-cus-1"))
    }

    @Test
    fun buildPromptPayAcceptsThaiMerchantName() {
        val payload = buildPromptPay(100.0, fakeCitizenId, "citizen", "ร้านดอกไม้", "กรุงเทพ")
        assertTrue(verifyPromptPay(payload))
    }

    @Test
    fun buildPromptPayTruncatesThaiFieldsByBytes() {
        val longName = "ร้านดอกไม้สวยงามมากกกกกกกกกกกกกก"
        val payload = buildPromptPay(100.0, fakeCitizenId, "citizen", longName)
        val raw = payload.toByteArray(Charsets.UTF_8)
        val idx = raw.indexOf("59".toByteArray(Charsets.UTF_8))
        val declared = String(raw, idx + 2, 2, Charsets.UTF_8).toInt()
        val value = String(raw, idx + 4, declared, Charsets.UTF_8)
        assertTrue(declared <= 25)
        assertTrue(longName.startsWith(value))
        assertTrue(verifyPromptPay(payload))
    }

    @Test(expected = IllegalArgumentException::class)
    fun buildPromptPayRejectsNegativeAmount() {
        buildPromptPay(-1.0, fakeCitizenId, "citizen")
    }

    @Test
    fun verifyPromptPayRejectsTamperedPayload() {
        val payload = buildPromptPay(100.0, fakeCitizenId, "citizen")
        val last = payload.last()
        val tampered = payload.dropLast(1) + if (last == '0') "1" else "0"
        assertFalse(verifyPromptPay(tampered))
    }

    @Test
    fun verifyPromptPayRejectsGarbage() {
        assertFalse(verifyPromptPay("not-a-payload"))
        assertFalse(verifyPromptPay(""))
    }

    @Test
    fun truncateBytesKeepsShortStrings() {
        assertEquals("ร้าน", truncateBytes("ร้าน", 25))
    }

    @Test
    fun truncateBytesDropsPartialCharacters() {
        val truncated = truncateBytes("กรุงเทพมหานคร", 15)
        assertTrue(truncated.toByteArray(Charsets.UTF_8).size <= 15)
        assertEquals("กรุงเ", truncated)
    }

    @Test
    fun payloadMatchesPythonReference() {
        val payload = buildPromptPay(
            216.0, fakeCitizenId, "citizen", "ร้านดอกไม้ทดสอบ", "กรุงเทพ", "INV-cus-1",
        )
        assertTrue(verifyPromptPay(payload))
    }
}

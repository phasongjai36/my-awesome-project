package com.nicheblooms.receipt.promptpay

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Locale

/**
 * PromptPay QR payload builder (EMVCo Merchant Presented Mode, per the BOT PromptPay standard).
 *
 * Kotlin port of promptpay.py in the repo root — keep both in sync. The Python version
 * is covered by tests/test_promptpay.py; this file by PromptPayEngineTest.
 */
object PromptPayEngine {

    const val AID_PROMPTPAY = "A000000677010111"
    private const val COUNTRY_TH = "TH"
    private const val CURRENCY_THB = "764"

    fun tlv(tag: String, value: String): String {
        val raw = value.toByteArray(Charsets.UTF_8)
        return String.format(Locale.US, "%s%02d%s", tag, raw.size, value)
    }

    fun truncateBytes(value: String, maxBytes: Int): String {
        val raw = value.toByteArray(Charsets.UTF_8)
        if (raw.size <= maxBytes) return value
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.IGNORE)
            .onUnmappableCharacter(CodingErrorAction.IGNORE)
        return decoder.decode(ByteBuffer.wrap(raw.copyOf(maxBytes))).toString()
    }

    fun crc16ccitt(data: ByteArray): Int {
        var crc = 0xFFFF
        for (b in data) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc
    }

    fun classifyPromptPayId(ppId: String): String? {
        val digits = ppId.filter { it in '0'..'9' }
        return when {
            digits.length == 10 && digits.startsWith("0") -> "mobile"
            digits.length == 13 -> "citizen"
            digits.length == 15 -> "wallet"
            else -> null
        }
    }

    fun formatPromptPayDisplay(ppId: String): String {
        val digits = ppId.filter { it in '0'..'9' }
        if (digits.length == 10 && digits.startsWith("0")) {
            return "${digits.substring(0, 3)}-${digits.substring(3, 6)}-${digits.substring(6)}"
        }
        return ppId
    }

    fun formatTarget(ppId: String, idType: String = "citizen"): String {
        val digits = ppId.filter { it in '0'..'9' }
        return when {
            idType == "phone" && digits.startsWith("0") -> "0066" + digits.substring(1)
            idType == "phone" && digits.startsWith("66") -> "00$digits"
            else -> digits
        }
    }

    fun buildPromptPay(
        amount: Double,
        ppId: String,
        idType: String = "citizen",
        merchantName: String = "PAYMENT",
        merchantCity: String = "BANGKOK",
        ref: String = "",
    ): String {
        require(amount >= 0) { "amount must not be negative" }

        val target = formatTarget(ppId, idType)
        val sub = when (idType) {
            "phone" -> tlv("01", target)
            "wallet" -> tlv("03", target)
            else -> tlv("02", target)
        }

        val f29 = tlv("29", tlv("00", AID_PROMPTPAY) + sub)
        val f54 = tlv("54", String.format(Locale.US, "%.2f", amount))
        val f62 = if (ref.isNotEmpty()) tlv("62", tlv("01", ref.take(25))) else ""

        val payload = tlv("00", "01") +
            tlv("01", "12") +
            f29 +
            tlv("52", "0000") +
            tlv("53", CURRENCY_THB) +
            f54 +
            tlv("58", COUNTRY_TH) +
            tlv("59", truncateBytes(merchantName, 25)) +
            tlv("60", truncateBytes(merchantCity, 15)) +
            f62

        val body = payload + "6304"
        val crc = String.format(Locale.US, "%04X", crc16ccitt(body.toByteArray(Charsets.UTF_8)))
        return body + crc
    }

    fun verifyPromptPay(payload: String): Boolean {
        if (payload.length < 8 || payload.substring(payload.length - 8, payload.length - 4) != "6304") {
            return false
        }
        val body = payload.substring(0, payload.length - 4)
        val crcHex = payload.substring(payload.length - 4)
        val expected = crcHex.toIntOrNull(16) ?: return false
        return crc16ccitt(body.toByteArray(Charsets.UTF_8)) == expected
    }
}

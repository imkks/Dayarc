package com.dayarc.qa

import com.dayarc.qa.reference.VoucherCodeFormat
import com.dayarc.qa.reference.VoucherFormatResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoucherFormatTest {

    // 24-char payload (product/channel/id stand-in) + checksum = 25 chars.
    private val payload = "DAYARC1YIN7K3M9QX2W5T8B4"
    private val code = VoucherCodeFormat.makeCode(payload)

    @Test fun generatedCodeIsGroupedAndValid() {
        assertTrue(code.contains("-"))
        val result = VoucherCodeFormat.validate(code)
        assertTrue(result is VoucherFormatResult.Valid)
        assertEquals(payload.length + 1, (result as VoucherFormatResult.Valid).normalized.length)
    }

    @Test fun caseInsensitiveAndUngroupedPasteAccepted() {
        assertTrue(VoucherCodeFormat.validate(code.lowercase()) is VoucherFormatResult.Valid)
        assertTrue(VoucherCodeFormat.validate(code.replace("-", "")) is VoucherFormatResult.Valid)
        assertTrue(VoucherCodeFormat.validate("  $code \n") is VoucherFormatResult.Valid)
    }

    @Test fun ambiguousCharsMappedCrockfordStyle() {
        // O→0, I/L→1: typing lookalikes still validates if payload had 0/1.
        val numericPayload = "01234567890123456789ABCD"
        val numericCode = VoucherCodeFormat.makeCode(numericPayload)
        val typedWithLetters = numericCode.replace('0', 'O').replace('1', 'l')
        assertTrue(VoucherCodeFormat.validate(typedWithLetters) is VoucherFormatResult.Valid)
    }

    @Test fun tamperedCharacterFailsChecksum() {
        val normalized = VoucherCodeFormat.normalize(code)
        val tampered = normalized.replaceRange(3, 4, if (normalized[3] == 'A') "B" else "A")
        val result = VoucherCodeFormat.validate(tampered)
        assertEquals(
            VoucherFormatResult.Invalid(VoucherFormatResult.Reason.BAD_CHECKSUM), result)
    }

    @Test fun wrongChecksumCharRejected() {
        val normalized = VoucherCodeFormat.normalize(code)
        val wrongLast = if (normalized.last() == '0') '1' else '0'
        val result = VoucherCodeFormat.validate(normalized.dropLast(1) + wrongLast)
        assertTrue(result is VoucherFormatResult.Invalid)
    }

    @Test fun emptyAndWhitespaceRejected() {
        assertEquals(VoucherFormatResult.Invalid(VoucherFormatResult.Reason.EMPTY),
            VoucherCodeFormat.validate(""))
        assertEquals(VoucherFormatResult.Invalid(VoucherFormatResult.Reason.EMPTY),
            VoucherCodeFormat.validate("   ---  "))
    }

    @Test fun tooShortAndTooLongRejected() {
        assertEquals(VoucherFormatResult.Invalid(VoucherFormatResult.Reason.BAD_LENGTH),
            VoucherCodeFormat.validate("ABCD-1234"))
        assertEquals(VoucherFormatResult.Invalid(VoucherFormatResult.Reason.BAD_LENGTH),
            VoucherCodeFormat.validate("A".repeat(65)))
    }

    @Test fun illegalCharactersRejected() {
        // U is excluded from Crockford; symbols/emoji/Devanagari never valid.
        val withU = VoucherCodeFormat.normalize(code).replaceRange(0, 1, "U")
        assertEquals(VoucherFormatResult.Invalid(VoucherFormatResult.Reason.BAD_CHARACTER),
            VoucherCodeFormat.validate(withU))
        assertTrue(VoucherCodeFormat.validate("DAYARC-🔥🔥🔥🔥-XXXX-XXXX-XXXX") is VoucherFormatResult.Invalid)
        assertTrue(VoucherCodeFormat.validate("दिनांक-1234-5678-90AB-CDEF") is VoucherFormatResult.Invalid)
    }

    @Test fun malformedFuzzNeverCrashesAndRarelyValidates() {
        val rng = java.util.Random(20261225L)
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789- !@#"
        var validCount = 0
        repeat(10_000) {
            val length = rng.nextInt(70)
            val candidate = (1..length).map { chars[rng.nextInt(chars.length)] }.joinToString("")
            if (VoucherCodeFormat.validate(candidate) is VoucherFormatResult.Valid) validCount++
        }
        // Format+checksum only: random pass rate must be tiny (~1/32 of
        // well-formed-length alphabet-only strings). Signature check is the
        // real gate in production; this guards parser robustness (PRD §15 AC).
        assertTrue("validCount=$validCount", validCount < 50)
    }
}

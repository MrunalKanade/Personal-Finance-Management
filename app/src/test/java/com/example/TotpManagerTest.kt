package com.example

import com.example.core.TotpManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TotpManagerTest {

    // Official RFC 6238 Appendix B SHA-1 test seed: ASCII "12345678901234567890"
    private val rfcSecretBase32 = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"

    @Test
    fun base32EncodeDecodeRoundTrip() {
        val raw = "12345678901234567890".toByteArray(Charsets.US_ASCII)
        val encoded = TotpManager.encodeBase32(raw)
        assertEquals(rfcSecretBase32, encoded)
        assertArrayEquals(raw, TotpManager.decodeBase32(encoded))
    }

    @Test
    fun generateSecretProducesValidBase32() {
        val secret = TotpManager.generateSecretBase32(20)
        assertEquals(32, secret.length)
        assertEquals(20, TotpManager.decodeBase32(secret).size)
        val formatted = TotpManager.formatSecretForDisplay(secret)
        assertEquals(secret, formatted.replace(" ", ""))
    }

    @Test
    fun rfc6238Sha1VectorsMatchLastSixDigits() {
        // RFC 6238 Appendix B (8-digit SHA-1 vectors mod 1,000,000):
        // T=59 -> step 1 -> 94287082 -> 287082
        // T=1111111109 -> step 37037036 -> 07081804 -> 081804
        // T=1234567890 -> step 41152263 -> 89005924 -> 005924
        // T=2000000000 -> step 66666666 -> 69279037 -> 279037
        assertEquals("287082", TotpManager.generateCodeForStep(rfcSecretBase32, 59L / 30L))
        assertEquals("081804", TotpManager.generateCodeForStep(rfcSecretBase32, 1111111109L / 30L))
        assertEquals("005924", TotpManager.generateCodeForStep(rfcSecretBase32, 1234567890L / 30L))
        assertEquals("279037", TotpManager.generateCodeForStep(rfcSecretBase32, 2000000000L / 30L))
    }

    @Test
    fun verifyCodeAcceptsWithinWindowAndRejectsWrongOrReplayedCodes() {
        val nowMs = 1_700_000_000_000L
        val currentStep = TotpManager.currentTimeStep(nowMs)
        val currentCode = TotpManager.generateCodeForStep(rfcSecretBase32, currentStep)
        val prevCode = TotpManager.generateCodeForStep(rfcSecretBase32, currentStep - 1)
        val tooOldCode = TotpManager.generateCodeForStep(rfcSecretBase32, currentStep - 2)

        val validNow = TotpManager.verifyCode(rfcSecretBase32, currentCode, nowMs = nowMs, lastUsedStep = 0L)
        assertTrue(validNow.valid)
        assertEquals(currentStep, validNow.matchedStep)
        assertFalse(validNow.replayed)

        val validPrev = TotpManager.verifyCode(rfcSecretBase32, prevCode, nowMs = nowMs, lastUsedStep = 0L)
        assertTrue(validPrev.valid)
        assertEquals(currentStep - 1, validPrev.matchedStep)

        val invalidOld = TotpManager.verifyCode(rfcSecretBase32, tooOldCode, nowMs = nowMs, lastUsedStep = 0L)
        assertFalse(invalidOld.valid)

        // Replay rejected when matched step <= lastUsedStep
        val replayed = TotpManager.verifyCode(rfcSecretBase32, currentCode, nowMs = nowMs, lastUsedStep = currentStep)
        assertFalse(replayed.valid)
        assertTrue(replayed.replayed)

        // Malformed / wrong inputs rejected
        assertFalse(TotpManager.verifyCode(rfcSecretBase32, "12ab56", nowMs = nowMs).valid)
        assertFalse(TotpManager.verifyCode(rfcSecretBase32, "12345", nowMs = nowMs).valid)
    }

    @Test
    fun recoveryCodesAreUniqueNormalizedAndSingleUse() {
        val codes = TotpManager.generateRecoveryCodes(8)
        assertEquals(8, codes.size)
        assertEquals(8, codes.toSet().size)

        val hashes = codes.map { TotpManager.hashRecoveryCode(it) }.toMutableList()
        val firstLowerNoDash = codes.first().lowercase().replace("-", "")
        val matched = TotpManager.findMatchingRecoveryHash(firstLowerNoDash, hashes)
        assertNotNull(matched)

        hashes.remove(matched)
        assertNull(TotpManager.findMatchingRecoveryHash(codes.first(), hashes))
    }

    @Test
    fun lockoutUsesExponentialBackoffAfterFiveFailures() {
        val baseNow = 1_000_000L
        assertEquals(0L, TotpManager.computeLockoutUntilMs(0, baseNow))
        assertEquals(0L, TotpManager.computeLockoutUntilMs(4, baseNow))

        val l5 = TotpManager.computeLockoutUntilMs(5, baseNow)
        val l6 = TotpManager.computeLockoutUntilMs(6, baseNow)
        val l7 = TotpManager.computeLockoutUntilMs(7, baseNow)

        assertEquals(baseNow + 60_000L, l5)
        assertEquals(baseNow + 120_000L, l6)
        assertEquals(baseNow + 240_000L, l7)
        assertTrue(TotpManager.isLockedOut(l5, baseNow + 10_000L))
        assertFalse(TotpManager.isLockedOut(l5, l5 + 1L))
    }

    @Test
    fun buildOtpAuthUriContainsStandardParameters() {
        val uri = TotpManager.buildOtpAuthUri(
            issuer = "WealthVault",
            accountLabel = "owner@example.com",
            secretBase32 = rfcSecretBase32
        )
        assertTrue(uri.startsWith("otpauth://totp/WealthVault:owner%40example.com?"))
        assertTrue(uri.contains("secret=$rfcSecretBase32"))
        assertTrue(uri.contains("issuer=WealthVault"))
        assertTrue(uri.contains("algorithm=SHA1"))
        assertTrue(uri.contains("digits=6"))
        assertTrue(uri.contains("period=30"))
    }
}

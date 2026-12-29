package com.example

import com.example.security.BackupDecryptResult
import com.example.security.EncryptedBackupManager
import com.example.util.DatedCashFlow
import com.example.util.FinancialCalculators
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class FinancialAndBackupTest {

    @Test
    fun savingsRate_computesExpectedPercentAndHandlesZeroIncome() {
        assertEquals(25.0, FinancialCalculators.savingsRatePercent(4000.0, 3000.0), 0.01)
        assertEquals(0.0, FinancialCalculators.savingsRatePercent(0.0, 500.0), 0.01)
        assertEquals(-25.0, FinancialCalculators.savingsRatePercent(2000.0, 2500.0), 0.01)
    }

    @Test
    fun fisherRealReturn_adjustsForInflation() {
        val real = FinancialCalculators.inflationAdjustedReturnPercent(10.0, 3.0)
        // (1.10 / 1.03 - 1) * 100 ≈ 6.796%
        assertEquals(6.796, real, 0.02)
    }

    @Test
    fun fireCalculator_returnsTargetAndPositiveYears() {
        val result = FinancialCalculators.calculateFire(
            currentInvested = 100_000.0,
            monthlyContribution = 2_000.0,
            annualExpenses = 40_000.0,
            safeWithdrawalRatePercent = 4.0,
            expectedRealReturnPercent = 7.0
        )
        assertEquals(1_000_000.0, result.fiNumber, 1.0)
        assertEquals(10.0, result.progressPercent, 0.1)
        assertNotNull(result.yearsToFi)
        assertTrue(result.yearsToFi!! in 12.0..20.0)
    }

    @Test
    fun mortgageSimulation_extraPaymentsSaveInterestAndMonths() {
        val sim = FinancialCalculators.simulateMortgage(
            principal = 300_000.0,
            annualInterestRatePercent = 6.0,
            termYears = 30,
            extraMonthlyPayment = 300.0,
            oneTimeLumpSum = 10_000.0
        )
        assertTrue(sim.standardMonthlyPayment > 1700.0 && sim.standardMonthlyPayment < 1900.0)
        assertTrue(sim.monthsSaved > 50)
        assertTrue(sim.interestSaved > 50_000.0)
        assertTrue(sim.acceleratedMonths < sim.standardMonths)
    }

    @Test
    fun timeWeightedReturn_compoundsPeriodsCorrectly() {
        // +10% then -10% = -1%
        val twr = FinancialCalculators.calculateTwReturnPercent(listOf(0.10, -0.10))
        assertEquals(-1.0, twr, 0.01)
    }

    @Test
    fun xirr_solvesSimpleOneYearTenPercentReturn() {
        val dayMs = 86_400_000L
        val flows = listOf(
            DatedCashFlow(timestampMillis = 0L, amount = -1000.0),
            DatedCashFlow(timestampMillis = 365L * dayMs, amount = 1100.0)
        )
        val xirr = FinancialCalculators.calculateXirrPercent(flows)
        assertNotNull(xirr)
        assertEquals(10.0, xirr!!, 0.15)
    }

    @Test
    fun xirr_returnsNullWhenOnlyOneSign() {
        val flows = listOf(
            DatedCashFlow(0L, -1000.0),
            DatedCashFlow(100_000L, -500.0)
        )
        assertNull(FinancialCalculators.calculateXirrPercent(flows))
    }

    @Test
    fun encryptedBackup_roundTripAndTamperRejection() {
        val samplePayload = """{"formatVersion":1,"wealthAccounts":[]}""".toByteArray(StandardCharsets.UTF_8)
        val encrypted = EncryptedBackupManager.encryptBytes(samplePayload, "correct-horse-battery".toCharArray())

        // Valid decrypt matches exact plaintext
        val decrypted = EncryptedBackupManager.decryptRawBytes(encrypted, "correct-horse-battery".toCharArray())
        assertArrayEquals(samplePayload, decrypted)

        // Wrong passphrase fails closed
        val wrongPass = runCatching {
            EncryptedBackupManager.decryptRawBytes(encrypted, "wrong-passphrase".toCharArray())
        }
        assertTrue(wrongPass.isFailure)

        // Flipping a byte inside the header/ciphertext triggers GCM AAD verification failure
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        val tamperedResult = EncryptedBackupManager.inspectAndDecrypt(tampered, "correct-horse-battery".toCharArray())
        assertEquals(BackupDecryptResult.WrongPassphraseOrCorrupted, tamperedResult)

        // Invalid magic rejected cleanly
        val badMagic = "NOT_A_BACKUP_FILE_12345678901234567890".toByteArray(StandardCharsets.UTF_8)
        assertEquals(
            BackupDecryptResult.InvalidFormat,
            EncryptedBackupManager.inspectAndDecrypt(badMagic, "correct-horse-battery".toCharArray())
        )

        // Unsupported format version rejected cleanly
        val badVersion = encrypted.copyOf()
        badVersion[4] = 0x7F.toByte()
        assertEquals(
            BackupDecryptResult.UnsupportedVersion,
            EncryptedBackupManager.inspectAndDecrypt(badVersion, "correct-horse-battery".toCharArray())
        )
    }
}

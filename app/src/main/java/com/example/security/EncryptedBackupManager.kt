package com.example.security

import androidx.room.withTransaction
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.DividendEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.ManualAssetEntity
import com.example.data.local.MintVaultDatabase
import com.example.data.local.NetWorthSnapshotEntity
import com.example.data.local.RecurringExpenseEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.StockHoldingEntity
import com.example.data.local.WealthAccountEntity
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupSummary(
    val formatVersion: Int,
    val exportedAtMillis: Long,
    val budgetCategories: Int,
    val expenses: Int,
    val incomes: Int,
    val recurringExpenses: Int,
    val savingsGoals: Int,
    val wealthAccounts: Int,
    val stockHoldings: Int,
    val dividends: Int,
    val manualAssets: Int,
    val netWorthSnapshots: Int
) {
    val totalRecords: Int
        get() = budgetCategories + expenses + incomes + recurringExpenses +
            savingsGoals + wealthAccounts + stockHoldings + dividends +
            manualAssets + netWorthSnapshots
}

data class DecryptedBackup(
    val summary: BackupSummary,
    val payload: JSONObject
)

sealed interface BackupDecryptResult {
    data class Success(val backup: DecryptedBackup) : BackupDecryptResult
    data object InvalidFormat : BackupDecryptResult
    data object UnsupportedVersion : BackupDecryptResult
    data object WrongPassphraseOrCorrupted : BackupDecryptResult
    data class Error(val message: String) : BackupDecryptResult
}

/**
 * Creates and restores device-independent encrypted `.mintvault` backup files.
 *
 * Binary layout:
 *  - [0..3]   Magic ASCII "MVLT"
 *  - [4]      Format version (0x01)
 *  - [5..8]   PBKDF2 iteration count (big-endian int, default 150_000)
 *  - [9..24]  Random 16-byte salt
 *  - [25..36] Random 12-byte GCM IV
 *  - [37..]   AES-256-GCM ciphertext + 128-bit auth tag (AAD = bytes [0..36])
 *
 * No Android Keystore keys are used so backups can be safely restored on another device
 * (including GrapheneOS or after factory reset) using only the user's backup passphrase.
 */
object EncryptedBackupManager {
    private val MAGIC = byteArrayOf('M'.code.toByte(), 'V'.code.toByte(), 'L'.code.toByte(), 'T'.code.toByte())
    const val FORMAT_VERSION: Byte = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val HEADER_LEN = 4 + 1 + 4 + SALT_LEN + IV_LEN // 37 bytes
    private const val DEFAULT_ITERATIONS = 150_000
    private const val MIN_ITERATIONS = 50_000
    private const val MAX_ITERATIONS = 2_000_000
    private const val GCM_TAG_BITS = 128
    const val MIN_PASSPHRASE_LENGTH = 8

    suspend fun exportEncryptedBytes(
        db: MintVaultDatabase,
        passphrase: CharArray
    ): ByteArray {
        val json = serializeDatabase(db)
        val plainBytes = json.toString().toByteArray(Charsets.UTF_8)
        return try {
            encryptBytes(plainBytes, passphrase)
        } finally {
            plainBytes.fill(0)
            passphrase.fill('\u0000')
        }
    }

    fun encryptBytes(
        plaintext: ByteArray,
        passphrase: CharArray,
        iterations: Int = DEFAULT_ITERATIONS
    ): ByteArray {
        require(passphrase.size >= MIN_PASSPHRASE_LENGTH) {
            "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
        }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }

        val header = ByteBuffer.allocate(HEADER_LEN).apply {
            put(MAGIC)
            put(FORMAT_VERSION)
            putInt(iterations)
            put(salt)
            put(iv)
        }.array()

        val keyBytes = deriveKeyBytes(passphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(header)
            val ciphertext = cipher.doFinal(plaintext)
            header + ciphertext
        } finally {
            keyBytes.fill(0)
        }
    }

    internal fun decryptRawBytes(
        fileBytes: ByteArray,
        passphrase: CharArray
    ): ByteArray {
        if (fileBytes.size < HEADER_LEN + 16) {
            throw IllegalArgumentException("INVALID_FORMAT")
        }
        if (!MAGIC.indices.all { fileBytes[it] == MAGIC[it] }) {
            throw IllegalArgumentException("INVALID_FORMAT")
        }
        val version = fileBytes[4].toInt()
        if (version != FORMAT_VERSION.toInt()) {
            throw UnsupportedOperationException("UNSUPPORTED_VERSION")
        }
        val buffer = ByteBuffer.wrap(fileBytes, 5, HEADER_LEN - 5)
        val iterations = buffer.int
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) {
            throw IllegalArgumentException("INVALID_FORMAT")
        }
        val salt = ByteArray(SALT_LEN).also { buffer.get(it) }
        val iv = ByteArray(IV_LEN).also { buffer.get(it) }
        val header = fileBytes.copyOfRange(0, HEADER_LEN)
        val ciphertext = fileBytes.copyOfRange(HEADER_LEN, fileBytes.size)

        val keyBytes = deriveKeyBytes(passphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(header)
            cipher.doFinal(ciphertext)
        } finally {
            keyBytes.fill(0)
        }
    }

    fun inspectAndDecrypt(
        fileBytes: ByteArray,
        passphrase: CharArray
    ): BackupDecryptResult {
        return try {
            val plainBytes = try {
                decryptRawBytes(fileBytes, passphrase)
            } catch (_: UnsupportedOperationException) {
                return BackupDecryptResult.UnsupportedVersion
            } catch (_: IllegalArgumentException) {
                return BackupDecryptResult.InvalidFormat
            } catch (_: AEADBadTagException) {
                return BackupDecryptResult.WrongPassphraseOrCorrupted
            }

            val jsonText = plainBytes.toString(Charsets.UTF_8)
            plainBytes.fill(0)

            val root = JSONObject(jsonText)
            val schemaVersion = root.optInt("formatVersion", -1)
            if (schemaVersion != FORMAT_VERSION.toInt()) {
                return BackupDecryptResult.UnsupportedVersion
            }
            val summary = BackupSummary(
                formatVersion = schemaVersion,
                exportedAtMillis = root.optLong("exportedAtMillis", 0L),
                budgetCategories = root.optJSONArray("budgetCategories")?.length() ?: 0,
                expenses = root.optJSONArray("expenses")?.length() ?: 0,
                incomes = root.optJSONArray("incomes")?.length() ?: 0,
                recurringExpenses = root.optJSONArray("recurringExpenses")?.length() ?: 0,
                savingsGoals = root.optJSONArray("savingsGoals")?.length() ?: 0,
                wealthAccounts = root.optJSONArray("wealthAccounts")?.length() ?: 0,
                stockHoldings = root.optJSONArray("stockHoldings")?.length() ?: 0,
                dividends = root.optJSONArray("dividends")?.length() ?: 0,
                manualAssets = root.optJSONArray("manualAssets")?.length() ?: 0,
                netWorthSnapshots = root.optJSONArray("netWorthSnapshots")?.length() ?: 0
            )
            BackupDecryptResult.Success(DecryptedBackup(summary = summary, payload = root))
        } catch (e: Exception) {
            BackupDecryptResult.Error(e.message ?: "Failed to decrypt backup.")
        } finally {
            passphrase.fill('\u0000')
        }
    }

    suspend fun restoreIntoDatabase(
        db: MintVaultDatabase,
        backup: DecryptedBackup
    ) {
        val root = backup.payload
        db.withTransaction {
            db.expenseDao().deleteAll()
            db.incomeDao().deleteAll()
            db.recurringExpenseDao().deleteAll()
            db.budgetCategoryDao().deleteAll()
            db.savingsGoalDao().deleteAll()
            db.wealthAccountDao().deleteAll()
            db.stockHoldingDao().deleteAll()
            db.dividendDao().deleteAll()
            db.manualAssetDao().deleteAll()
            db.netWorthSnapshotDao().deleteAll()

            root.optJSONArray("budgetCategories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.budgetCategoryDao().insert(
                        BudgetCategoryEntity(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            monthlyLimitUsd = o.getDouble("monthlyLimitUsd"),
                            alertThresholdPercent = o.optInt("alertThresholdPercent", 80),
                            colorHex = o.getLong("colorHex"),
                            iconKey = o.getString("iconKey")
                        )
                    )
                }
            }

            root.optJSONArray("expenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.expenseDao().insert(
                        ExpenseEntity(
                            id = o.getLong("id"),
                            categoryId = o.getLong("categoryId"),
                            amountUsd = o.getDouble("amountUsd"),
                            merchantOrNote = o.optString("merchantOrNote", ""),
                            timestampMillis = o.getLong("timestampMillis")
                        )
                    )
                }
            }

            root.optJSONArray("incomes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.incomeDao().insert(
                        IncomeEntity(
                            id = o.getLong("id"),
                            sourceName = o.getString("sourceName"),
                            amountUsd = o.getDouble("amountUsd"),
                            timestampMillis = o.getLong("timestampMillis")
                        )
                    )
                }
            }

            root.optJSONArray("recurringExpenses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.recurringExpenseDao().insert(
                        RecurringExpenseEntity(
                            id = o.getLong("id"),
                            categoryId = o.getLong("categoryId"),
                            amountUsd = o.getDouble("amountUsd"),
                            merchantOrNote = o.optString("merchantOrNote", ""),
                            frequency = o.optString("frequency", RecurringExpenseEntity.FREQ_MONTHLY),
                            nextDueDateMillis = o.getLong("nextDueDateMillis"),
                            isActive = o.optBoolean("isActive", true),
                            lastProcessedMillis = if (o.isNull("lastProcessedMillis")) null else o.getLong("lastProcessedMillis")
                        )
                    )
                }
            }

            root.optJSONArray("savingsGoals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.savingsGoalDao().insert(
                        SavingsGoalEntity(
                            id = o.getLong("id"),
                            title = o.getString("title"),
                            targetAmountUsd = o.getDouble("targetAmountUsd"),
                            currentAmountUsd = o.getDouble("currentAmountUsd"),
                            targetDateMillis = if (o.isNull("targetDateMillis")) null else o.getLong("targetDateMillis"),
                            accentColorHex = o.getLong("accentColorHex"),
                            iconKey = o.getString("iconKey"),
                            isDebtPayoff = o.optBoolean("isDebtPayoff", false),
                            linkedDebtId = if (o.isNull("linkedDebtId")) null else o.getLong("linkedDebtId"),
                            paymentAmountUsd = o.optDouble("paymentAmountUsd", 0.0)
                        )
                    )
                }
            }

            root.optJSONArray("wealthAccounts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.wealthAccountDao().insert(
                        WealthAccountEntity(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            accountType = o.getString("accountType"),
                            balanceUsd = o.getDouble("balanceUsd"),
                            currencyCode = o.optString("currencyCode", "USD"),
                            nativeBalance = o.optDouble("nativeBalance", o.getDouble("balanceUsd")),
                            alreadyPaidUsd = o.optDouble("alreadyPaidUsd", 0.0),
                            nativeAlreadyPaid = o.optDouble("nativeAlreadyPaid", 0.0),
                            monthlyPaymentUsd = o.optDouble("monthlyPaymentUsd", 0.0),
                            nativeMonthlyPayment = o.optDouble("nativeMonthlyPayment", 0.0),
                            paymentFrequency = o.optString("paymentFrequency", WealthAccountEntity.FREQ_MONTHLY),
                            nextPaymentDateMillis = if (o.isNull("nextPaymentDateMillis")) null else o.getLong("nextPaymentDateMillis"),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("stockHoldings")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.stockHoldingDao().insert(
                        StockHoldingEntity(
                            id = o.getLong("id"),
                            symbol = o.getString("symbol"),
                            companyName = o.getString("companyName"),
                            shares = o.getDouble("shares"),
                            averageCostBasisNative = o.getDouble("averageCostBasisNative"),
                            nativeCurrency = o.optString("nativeCurrency", "USD"),
                            lastPriceNative = o.optDouble("lastPriceNative", 0.0),
                            previousCloseNative = o.optDouble("previousCloseNative", 0.0),
                            sparklineClosesCsv = o.optString("sparklineClosesCsv", ""),
                            lastUpdatedMillis = o.optLong("lastUpdatedMillis", 0L)
                        )
                    )
                }
            }

            root.optJSONArray("dividends")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.dividendDao().insert(
                        DividendEntity(
                            id = o.getLong("id"),
                            symbol = o.getString("symbol"),
                            amountUsd = o.getDouble("amountUsd"),
                            payDateMillis = o.getLong("payDateMillis"),
                            isReceived = o.optBoolean("isReceived", false),
                            notes = o.optString("notes", "")
                        )
                    )
                }
            }

            root.optJSONArray("manualAssets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.manualAssetDao().insert(
                        ManualAssetEntity(
                            id = o.getLong("id"),
                            name = o.getString("name"),
                            assetType = o.optString("assetType", ManualAssetEntity.TYPE_PHYSICAL),
                            valuationUsd = o.getDouble("valuationUsd"),
                            nativeValuation = o.optDouble("nativeValuation", o.getDouble("valuationUsd")),
                            currencyCode = o.optString("currencyCode", "USD"),
                            quantity = o.optDouble("quantity", 1.0),
                            unitLabel = o.optString("unitLabel", ""),
                            purchasePriceUsd = o.optDouble("purchasePriceUsd", 0.0),
                            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("netWorthSnapshots")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.netWorthSnapshotDao().upsert(
                        NetWorthSnapshotEntity(
                            dateKey = o.getString("dateKey"),
                            timestampMillis = o.getLong("timestampMillis"),
                            cashAssetsUsd = o.getDouble("cashAssetsUsd"),
                            savingsGoalsUsd = o.getDouble("savingsGoalsUsd"),
                            portfolioValueUsd = o.getDouble("portfolioValueUsd"),
                            liabilitiesUsd = o.getDouble("liabilitiesUsd"),
                            netWorthUsd = o.getDouble("netWorthUsd")
                        )
                    )
                }
            }
        }
    }

    private suspend fun serializeDatabase(db: MintVaultDatabase): JSONObject {
        val root = JSONObject()
        root.put("formatVersion", FORMAT_VERSION.toInt())
        root.put("exportedAtMillis", System.currentTimeMillis())

        val categories = JSONArray()
        val catList = db.openHelper.readableDatabase
            .query("SELECT id, name, monthlyLimitUsd, alertThresholdPercent, colorHex, iconKey FROM budget_categories")
            .use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            JSONObject()
                                .put("id", c.getLong(0))
                                .put("name", c.getString(1))
                                .put("monthlyLimitUsd", c.getDouble(2))
                                .put("alertThresholdPercent", c.getInt(3))
                                .put("colorHex", c.getLong(4))
                                .put("iconKey", c.getString(5))
                        )
                    }
                }
            }
        catList.forEach { categories.put(it) }
        root.put("budgetCategories", categories)

        val expenses = JSONArray()
        db.openHelper.readableDatabase
            .query("SELECT id, categoryId, amountUsd, merchantOrNote, timestampMillis FROM expenses")
            .use { c ->
                while (c.moveToNext()) {
                    expenses.put(
                        JSONObject()
                            .put("id", c.getLong(0))
                            .put("categoryId", c.getLong(1))
                            .put("amountUsd", c.getDouble(2))
                            .put("merchantOrNote", c.getString(3))
                            .put("timestampMillis", c.getLong(4))
                    )
                }
            }
        root.put("expenses", expenses)

        val incomes = JSONArray()
        db.openHelper.readableDatabase
            .query("SELECT id, sourceName, amountUsd, timestampMillis FROM incomes")
            .use { c ->
                while (c.moveToNext()) {
                    incomes.put(
                        JSONObject()
                            .put("id", c.getLong(0))
                            .put("sourceName", c.getString(1))
                            .put("amountUsd", c.getDouble(2))
                            .put("timestampMillis", c.getLong(3))
                    )
                }
            }
        root.put("incomes", incomes)

        val recurring = JSONArray()
        db.openHelper.readableDatabase
            .query("SELECT id, categoryId, amountUsd, merchantOrNote, frequency, nextDueDateMillis, isActive, lastProcessedMillis FROM recurring_expenses")
            .use { c ->
                while (c.moveToNext()) {
                    recurring.put(
                        JSONObject()
                            .put("id", c.getLong(0))
                            .put("categoryId", c.getLong(1))
                            .put("amountUsd", c.getDouble(2))
                            .put("merchantOrNote", c.getString(3))
                            .put("frequency", c.getString(4))
                            .put("nextDueDateMillis", c.getLong(5))
                            .put("isActive", c.getInt(6) == 1)
                            .put("lastProcessedMillis", if (c.isNull(7)) JSONObject.NULL else c.getLong(7))
                    )
                }
            }
        root.put("recurringExpenses", recurring)

        val goals = JSONArray()
        db.openHelper.readableDatabase
            .query("SELECT id, title, targetAmountUsd, currentAmountUsd, targetDateMillis, accentColorHex, iconKey, isDebtPayoff, linkedDebtId, paymentAmountUsd FROM savings_goals")
            .use { c ->
                while (c.moveToNext()) {
                    goals.put(
                        JSONObject()
                            .put("id", c.getLong(0))
                            .put("title", c.getString(1))
                            .put("targetAmountUsd", c.getDouble(2))
                            .put("currentAmountUsd", c.getDouble(3))
                            .put("targetDateMillis", if (c.isNull(4)) JSONObject.NULL else c.getLong(4))
                            .put("accentColorHex", c.getLong(5))
                            .put("iconKey", c.getString(6))
                            .put("isDebtPayoff", c.getInt(7) == 1)
                            .put("linkedDebtId", if (c.isNull(8)) JSONObject.NULL else c.getLong(8))
                            .put("paymentAmountUsd", c.getDouble(9))
                    )
                }
            }
        root.put("savingsGoals", goals)

        val accounts = JSONArray()
        db.wealthAccountDao().getAllOnce().forEach { a ->
            accounts.put(
                JSONObject()
                    .put("id", a.id)
                    .put("name", a.name)
                    .put("accountType", a.accountType)
                    .put("balanceUsd", a.balanceUsd)
                    .put("currencyCode", a.currencyCode)
                    .put("nativeBalance", a.nativeBalance)
                    .put("alreadyPaidUsd", a.alreadyPaidUsd)
                    .put("nativeAlreadyPaid", a.nativeAlreadyPaid)
                    .put("monthlyPaymentUsd", a.monthlyPaymentUsd)
                    .put("nativeMonthlyPayment", a.nativeMonthlyPayment)
                    .put("paymentFrequency", a.paymentFrequency)
                    .put("nextPaymentDateMillis", a.nextPaymentDateMillis ?: JSONObject.NULL)
                    .put("updatedAtMillis", a.updatedAtMillis)
            )
        }
        root.put("wealthAccounts", accounts)

        val holdings = JSONArray()
        db.stockHoldingDao().getAllOnce().forEach { h ->
            holdings.put(
                JSONObject()
                    .put("id", h.id)
                    .put("symbol", h.symbol)
                    .put("companyName", h.companyName)
                    .put("shares", h.shares)
                    .put("averageCostBasisNative", h.averageCostBasisNative)
                    .put("nativeCurrency", h.nativeCurrency)
                    .put("lastPriceNative", h.lastPriceNative)
                    .put("previousCloseNative", h.previousCloseNative)
                    .put("sparklineClosesCsv", h.sparklineClosesCsv)
                    .put("lastUpdatedMillis", h.lastUpdatedMillis)
            )
        }
        root.put("stockHoldings", holdings)

        val dividends = JSONArray()
        db.dividendDao().getAllOnce().forEach { d ->
            dividends.put(
                JSONObject()
                    .put("id", d.id)
                    .put("symbol", d.symbol)
                    .put("amountUsd", d.amountUsd)
                    .put("payDateMillis", d.payDateMillis)
                    .put("isReceived", d.isReceived)
                    .put("notes", d.notes)
            )
        }
        root.put("dividends", dividends)

        val manualAssets = JSONArray()
        db.manualAssetDao().getAllOnce().forEach { m ->
            manualAssets.put(
                JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("assetType", m.assetType)
                    .put("valuationUsd", m.valuationUsd)
                    .put("nativeValuation", m.nativeValuation)
                    .put("currencyCode", m.currencyCode)
                    .put("quantity", m.quantity)
                    .put("unitLabel", m.unitLabel)
                    .put("purchasePriceUsd", m.purchasePriceUsd)
                    .put("updatedAtMillis", m.updatedAtMillis)
            )
        }
        root.put("manualAssets", manualAssets)

        val snapshots = JSONArray()
        db.netWorthSnapshotDao().getAllOnce().forEach { s ->
            snapshots.put(
                JSONObject()
                    .put("dateKey", s.dateKey)
                    .put("timestampMillis", s.timestampMillis)
                    .put("cashAssetsUsd", s.cashAssetsUsd)
                    .put("savingsGoalsUsd", s.savingsGoalsUsd)
                    .put("portfolioValueUsd", s.portfolioValueUsd)
                    .put("liabilitiesUsd", s.liabilitiesUsd)
                    .put("netWorthUsd", s.netWorthUsd)
            )
        }
        root.put("netWorthSnapshots", snapshots)

        return root
    }

    private fun deriveKeyBytes(passphrase: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

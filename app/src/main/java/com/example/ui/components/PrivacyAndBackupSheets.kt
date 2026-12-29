package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AuthAuditLogEntity
import com.example.security.DecryptedBackup
import com.example.security.EncryptedBackupManager
import com.example.ui.theme.NumericTextStyles
import com.example.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyDashboardSheet(
    offlineOnlyMode: Boolean,
    privateNotificationsEnabled: Boolean,
    autoHideBalancesOnStartup: Boolean,
    autoStockUpdatesEnabled: Boolean,
    fxRatesPerUsd: Map<String, Double>,
    authAuditLogs: List<AuthAuditLogEntity>,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onTogglePrivateNotifications: (Boolean) -> Unit,
    onToggleAutoHideStartup: (Boolean) -> Unit,
    onToggleAutoStockUpdates: (Boolean) -> Unit,
    onSaveManualFxRate: (String, Double) -> Unit,
    onClearAuthLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var selectedFxCurrency by remember { mutableStateOf("EUR") }
    var manualRateInput by remember(selectedFxCurrency, fxRatesPerUsd) {
        mutableStateOf(String.format(Locale.US, "%.4f", fxRatesPerUsd[selectedFxCurrency] ?: 1.0))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = colors.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Privacy Dashboard",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
            }

            // Philosophy Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Your wealth. Your device. Your rules.",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary
                    )
                    Text(
                        text = "No mandatory accounts. No advertising. No tracking or analytics. No proprietary cloud dependency.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )
                }
            }

            // Privacy Toggles
            PrivacyToggleRow(
                title = "Offline Only Mode",
                subtitle = "Blocks all outbound network requests at the HTTP layer.",
                checked = offlineOnlyMode,
                onCheckedChange = onToggleOfflineOnly,
                testTag = "offline_only_mode_switch"
            )
            PrivacyToggleRow(
                title = "Private Notifications",
                subtitle = "Removes amounts & names from alerts and hides content on the lock screen.",
                checked = privateNotificationsEnabled,
                onCheckedChange = onTogglePrivateNotifications,
                testTag = "private_notifications_switch"
            )
            PrivacyToggleRow(
                title = "Auto-Hide Balances on Startup",
                subtitle = "Starts every session with Quick Hide masking enabled (••••••).",
                checked = autoHideBalancesOnStartup,
                onCheckedChange = onToggleAutoHideStartup,
                testTag = "auto_hide_startup_switch"
            )
            PrivacyToggleRow(
                title = "Automatic Price Updates",
                subtitle = "Automatically refresh Yahoo Finance quotes & FX when online.",
                checked = autoStockUpdatesEnabled,
                onCheckedChange = onToggleAutoStockUpdates,
                testTag = "auto_stock_updates_switch"
            )

            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

            // External Services Transparency Table
            Text(
                text = "EXTERNAL SERVICES",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ServiceAuditRow(
                        name = "Yahoo Finance (HTTPS / TLS)",
                        purpose = if (offlineOnlyMode) "Blocked by Offline Only Mode" else "Optional live stock quotes & fallback FX history",
                        isActive = !offlineOnlyMode
                    )
                    ServiceAuditRow(
                        name = "Frankfurter / ECB (HTTPS / TLS)",
                        purpose = if (offlineOnlyMode) "Blocked by Offline Only Mode" else "Online-only currency conversion & past-date rates",
                        isActive = !offlineOnlyMode
                    )
                    ServiceAuditRow(
                        name = "Financial RSS Feeds (HTTPS / TLS)",
                        purpose = if (offlineOnlyMode) "Blocked by Offline Only Mode" else "Bloomberg, WSJ, NYT, Brussels Times, FT, CNBC, MarketWatch, BBC, Economist & Yahoo (on demand)",
                        isActive = !offlineOnlyMode
                    )
                    ServiceAuditRow(
                        name = "Advertising / Ad SDKs",
                        purpose = "None included",
                        isActive = false
                    )
                    ServiceAuditRow(
                        name = "Analytics / Crash Telemetry",
                        purpose = "None included",
                        isActive = false
                    )
                    ServiceAuditRow(
                        name = "Cloud Accounts / Sync",
                        purpose = "None — 100% local SQLite & SAF backups",
                        isActive = false
                    )
                }
            }

            // Permissions Audit
            Text(
                text = "PERMISSION AUDIT",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("• INTERNET & ACCESS_NETWORK_STATE (blocked in Offline Only Mode)", style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                    Text("• POST_NOTIFICATIONS (optional runtime prompt for local alerts)", style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                    Text("• HIDE_OVERLAY_WINDOWS (tapjacking protection on Android 12+)", style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                    Text("• No storage, camera, microphone, location, or contacts permissions", style = MaterialTheme.typography.bodySmall, color = colors.primary)
                }
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

            // Manual FX Rate Override (great for Offline Only Mode)
            Text(
                text = "MANUAL CURRENCY RATES (PER 1 USD)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("EUR", "GBP", "CAD", "JPY", "CHF").forEach { code ->
                    val selected = selectedFxCurrency == code
                    FilledTonalButton(
                        onClick = { selectedFxCurrency = code },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = code,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = manualRateInput,
                    onValueChange = { manualRateInput = it },
                    label = { Text("1 USD in $selectedFxCurrency") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val parsed = manualRateInput.replace(",", ".").toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            onSaveManualFxRate(selectedFxCurrency, parsed)
                        }
                    },
                    modifier = Modifier.testTag("save_manual_fx_button")
                ) {
                    Text("Save")
                }
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

            // Failed Authentication History
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SECURITY EVENT HISTORY (${authAuditLogs.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (authAuditLogs.isNotEmpty()) {
                    TextButton(onClick = onClearAuthLogs) {
                        Text("Clear")
                    }
                }
            }

            if (authAuditLogs.isEmpty()) {
                Text(
                    text = "No failed PIN attempts or lockouts recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            } else {
                val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    authAuditLogs.take(15).forEach { log ->
                        val isWarning = log.eventType != AuthAuditLogEntity.EVENT_EXPORT_AUTH_SUCCESS
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isWarning) colors.errorContainer.copy(alpha = 0.5f) else colors.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isWarning) colors.error else colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (log.eventType) {
                                            AuthAuditLogEntity.EVENT_FAILED_PIN -> "Failed PIN attempt"
                                            AuthAuditLogEntity.EVENT_LOCKOUT -> "Brute-force cooldown"
                                            else -> "Authenticated backup export"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = log.details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = fmt.format(Date(log.timestampMillis)),
                                    style = NumericTextStyles.figureSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ServiceAuditRow(name: String, purpose: String, isActive: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
            Text(purpose, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Icon(
            imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = if (isActive) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncryptedBackupSheet(
    lastBackupTimestampMillis: Long,
    monthlyReminderEnabled: Boolean,
    requiresPinReauth: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    onRequestExport: (passphrase: String) -> Unit,
    onRequestImport: (passphrase: String, onError: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var exportPass by remember { mutableStateOf("") }
    var exportConfirm by remember { mutableStateOf("") }
    var importPass by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }

    val lastBackupLabel = remember(lastBackupTimestampMillis) {
        if (lastBackupTimestampMillis <= 0L) "No backup created yet"
        else "Last backup: ${DateUtils.formatShortDate(lastBackupTimestampMillis)}"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Encrypted Local Backup",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(lastBackupLabel, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(
                        text = "Uses AES-256-GCM + PBKDF2WithHmacSHA256 (150,000 rounds) with authenticated headers. Independent of device keys so .mintvault files restore on any Android device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            PrivacyToggleRow(
                title = "Monthly Backup Reminder",
                subtitle = "Shows a subtle in-app banner if over 30 days since your last backup.",
                checked = monthlyReminderEnabled,
                onCheckedChange = onToggleReminder,
                testTag = "monthly_backup_reminder_switch"
            )

            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

            Text("EXPORT .MINTVAULT BACKUP", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            if (requiresPinReauth) {
                Text(
                    text = "You will be asked to verify your PIN or biometrics before exporting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primary
                )
            }
            OutlinedTextField(
                value = exportPass,
                onValueChange = { exportPass = it; statusError = null },
                label = { Text("Backup Passphrase (min ${EncryptedBackupManager.MIN_PASSPHRASE_LENGTH} chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("backup_export_passphrase")
            )
            OutlinedTextField(
                value = exportConfirm,
                onValueChange = { exportConfirm = it; statusError = null },
                label = { Text("Confirm Passphrase") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    when {
                        exportPass.length < EncryptedBackupManager.MIN_PASSPHRASE_LENGTH ->
                            statusError = "Passphrase must be at least ${EncryptedBackupManager.MIN_PASSPHRASE_LENGTH} characters."
                        exportPass != exportConfirm ->
                            statusError = "Export passphrases do not match."
                        else -> {
                            val pass = exportPass
                            exportPass = ""
                            exportConfirm = ""
                            onRequestExport(pass)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("export_mintvault_button")
            ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Choose Destination & Export")
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

            Text("RESTORE .MINTVAULT BACKUP", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            OutlinedTextField(
                value = importPass,
                onValueChange = { importPass = it; statusError = null },
                label = { Text("Passphrase used when exported") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("backup_import_passphrase")
            )
            FilledTonalButton(
                onClick = {
                    if (importPass.isBlank()) {
                        statusError = "Enter the backup passphrase first."
                    } else {
                        val pass = importPass
                        importPass = ""
                        onRequestImport(pass) { err -> statusError = err }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("import_mintvault_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick .mintvault File & Verify")
            }

            if (statusError != null) {
                Text(
                    text = statusError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
            }

            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}

@Composable
fun ConfirmRestoreBackupDialog(
    backup: DecryptedBackup,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val s = backup.summary
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.primary) },
        title = { Text("Verified Backup Ready") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Backup integrity & format v${s.formatVersion} verified. Restoring will replace your current real vault with:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• ${s.wealthAccounts} accounts & debts\n• ${s.budgetCategories} budgets · ${s.expenses} expenses · ${s.incomes} incomes\n• ${s.savingsGoals} goals · ${s.stockHoldings} holdings · ${s.dividends} dividends\n• ${s.manualAssets} real-estate/physical assets\n• ${s.netWorthSnapshots} net worth history points",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = "Total: ${s.totalRecords} records. This cannot be undone.",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.error
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_restore_button")) {
                Text("Replace & Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    )
}

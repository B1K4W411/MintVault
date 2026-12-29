package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AutoLockTimeout
import com.example.data.preferences.SupportedCurrency
import com.example.notifications.BudgetAlertNotifier
import com.example.ui.components.SetupPinSheet
import com.example.ui.components.WealthCard
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.NumericTextStyles
import com.example.ui.viewmodel.MainFinanceUiState
import com.example.util.DateUtils
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainFinanceUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAccentColor: (AppAccentColor) -> Unit,
    onSelectCurrency: (SupportedCurrency) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleExpenseNotifications: (Boolean) -> Unit,
    onToggleScreenshotProtection: (Boolean) -> Unit,
    onTogglePrivacyMask: (Boolean) -> Unit,
    onToggleBiometricUnlock: (Boolean) -> Unit,
    onSelectAutoLockTimeout: (AutoLockTimeout) -> Unit,
    onSaveVaultPin: (String) -> Boolean,
    onDisableVaultLock: () -> Unit,
    onLockVaultNow: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenPrivacyDashboard: () -> Unit,
    onOpenEncryptedBackup: () -> Unit,
    onOpenFinancialTools: () -> Unit,
    onOpenNews: () -> Unit = {},
    onOpenFxConverter: () -> Unit = {},
    onEnterGhostMode: () -> Unit,
    onExitGhostMode: () -> Unit,
    onResetGhostMode: () -> Unit,
    onUnlockDarkSide: () -> Unit,
    onClearAllData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifier = remember(context) { BudgetAlertNotifier(context) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showPinSetupSheet by remember { mutableStateOf(false) }
    var permissionDeniedNote by remember { mutableStateOf(false) }
    var pendingToggleAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val colors = MaterialTheme.colorScheme

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            pendingToggleAction?.invoke()
        } else {
            permissionDeniedNote = true
        }
        pendingToggleAction = null
    }

    fun requestNotificationToggle(enable: Boolean, applyToggle: (Boolean) -> Unit) {
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifier.hasPermission()) {
            pendingToggleAction = { applyToggle(true) }
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionDeniedNote = false
            applyToggle(enable)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_settings),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onSurface,
                    navigationIconContentColor = colors.onSurface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Language Selector (Compact Dropdown)
            item {
                var languageMenuExpanded by remember { mutableStateOf(false) }
                val currentLanguageLabel = if (state.preferences.language == AppLanguage.SYSTEM) {
                    stringResource(R.string.system_default)
                } else {
                    "${state.preferences.language.nativeName} · ${state.preferences.language.englishName}"
                }

                WealthCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = stringResource(R.string.language_section),
                            tint = colors.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.language_section),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.language_section_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .semantics { role = Role.DropdownList }
                                .clickable { languageMenuExpanded = !languageMenuExpanded }
                                .testTag("language_dropdown")
                        ) {
                            OutlinedTextField(
                                value = currentLanguageLabel,
                                onValueChange = {},
                                readOnly = true,
                                enabled = false,
                                singleLine = true,
                                label = { Text(stringResource(R.string.language_dropdown_label)) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = if (languageMenuExpanded) {
                                            Icons.Rounded.KeyboardArrowUp
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = stringResource(R.string.language_dropdown_label)
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = colors.onSurface,
                                    disabledBorderColor = if (languageMenuExpanded) colors.primary else colors.outline,
                                    disabledLabelColor = if (languageMenuExpanded) colors.primary else colors.onSurfaceVariant,
                                    disabledTrailingIconColor = if (languageMenuExpanded) colors.primary else colors.onSurfaceVariant,
                                    disabledContainerColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        AnimatedVisibility(
                            visible = languageMenuExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, colors.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    AppLanguage.entries.forEachIndexed { index, lang ->
                                        val selected = state.preferences.language == lang
                                        val optionText = if (lang == AppLanguage.SYSTEM) {
                                            stringResource(R.string.system_default)
                                        } else {
                                            "${lang.nativeName} (${lang.englishName})"
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .background(
                                                    if (selected) colors.primaryContainer.copy(alpha = 0.35f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    languageMenuExpanded = false
                                                    onSelectLanguage(lang)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                                .testTag("language_option_${lang.tag}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = optionText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (selected) colors.primary else colors.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = colors.primary
                                                )
                                            }
                                        }
                                        if (index < AppLanguage.entries.lastIndex) {
                                            HorizontalDivider(
                                                color = colors.outlineVariant.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Appearance: Light/Dark Mode + Accent Color Selector
            item {
                val selectedMode = state.preferences.themeMode
                val selectedAccent = state.preferences.accentColor

                WealthCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = stringResource(R.string.theme_colors_section),
                                tint = colors.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.theme_colors_section),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = "${stringResource(selectedMode.labelResId)} · ${stringResource(selectedAccent.labelResId)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Live Miniature Preview of active mode + accent color
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.appearance_preview_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.68f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(colors.primary)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.primary
                            ) {
                                Text(
                                    text = stringResource(selectedAccent.labelResId),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Option 1: Light / Dark Mode
                    Text(
                        text = stringResource(R.string.theme_mode_section),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.theme_mode_section_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeModeCard(
                                mode = AppThemeMode.SYSTEM,
                                icon = Icons.Rounded.BrightnessAuto,
                                selected = selectedMode == AppThemeMode.SYSTEM,
                                onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeModeCard(
                                mode = AppThemeMode.LIGHT,
                                icon = Icons.Rounded.LightMode,
                                selected = selectedMode == AppThemeMode.LIGHT,
                                onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeModeCard(
                                mode = AppThemeMode.SOFT_LIGHT,
                                icon = Icons.Rounded.WbSunny,
                                selected = selectedMode == AppThemeMode.SOFT_LIGHT,
                                onClick = { onSelectThemeMode(AppThemeMode.SOFT_LIGHT) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeModeCard(
                                mode = AppThemeMode.DARK,
                                icon = Icons.Rounded.DarkMode,
                                selected = selectedMode == AppThemeMode.DARK,
                                onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ThemeModeCard(
                            mode = AppThemeMode.AMOLED,
                            icon = Icons.Rounded.Contrast,
                            selected = selectedMode == AppThemeMode.AMOLED,
                            onClick = { onSelectThemeMode(AppThemeMode.AMOLED) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = colors.outline.copy(alpha = 0.55f)
                    )

                    // Option 2: Accent Color Picker (4x2 Swatch Grid)
                    Text(
                        text = stringResource(R.string.accent_color_section),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.accent_color_section_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val accentRows = remember { AppAccentColor.entries.chunked(4) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        accentRows.forEach { rowColors ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowColors.forEach { accent ->
                                    val isSelected = selectedAccent == accent
                                    AccentColorTile(
                                        accent = accent,
                                        selected = isSelected,
                                        onClick = { onSelectAccentColor(accent) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Security & Privacy Shield Card
            item {
                val posture = state.securityPosture
                val pinActive = state.preferences.appLockEnabled && state.hasPinConfigured

                WealthCard(borderColor = colors.primary.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = stringResource(R.string.security_privacy_section),
                                tint = colors.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.security_privacy_section),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (posture != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.security_safeguards_summary,
                                        posture.activeSafeguardCount,
                                        posture.totalSafeguardCount
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Screenshot & Screen Recording Block (FLAG_SECURE)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.screenshot_shield_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.screenshot_shield_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.preferences.screenshotProtectionEnabled,
                            onCheckedChange = onToggleScreenshotProtection,
                            modifier = Modifier.testTag("screenshot_shield_switch")
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = colors.outline.copy(alpha = 0.5f)
                    )

                    // App Vault PIN Lock
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_vault_lock_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    if (pinActive) R.string.app_vault_lock_sub_on else R.string.app_vault_lock_sub_off
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = pinActive,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    showPinSetupSheet = true
                                } else {
                                    onDisableVaultLock()
                                }
                            },
                            modifier = Modifier.testTag("vault_pin_lock_switch")
                        )
                    }

                    if (pinActive) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showPinSetupSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("change_pin_button")
                            ) {
                                Text(stringResource(R.string.change_vault_pin))
                            }
                            OutlinedButton(
                                onClick = {
                                    onLockVaultNow()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_lock_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.lock_vault_now))
                            }
                        }

                        if (state.canUseBiometrics) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.biometric_unlock_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.biometric_unlock_sub),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = state.preferences.biometricUnlockEnabled,
                                    onCheckedChange = onToggleBiometricUnlock,
                                    modifier = Modifier.testTag("biometric_unlock_switch")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.auto_lock_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AutoLockTimeout.IMMEDIATE to R.string.auto_lock_immediate,
                                AutoLockTimeout.ONE_MINUTE to R.string.auto_lock_1m,
                                AutoLockTimeout.FIVE_MINUTES to R.string.auto_lock_5m
                            ).forEach { (timeout, labelRes) ->
                                val selected = state.preferences.autoLockTimeout == timeout
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectAutoLockTimeout(timeout) },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primaryContainer,
                                        selectedLabelColor = colors.primary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = colors.outline.copy(alpha = 0.5f)
                    )

                    // Discreet Balance Masking
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.privacy_mask_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.privacy_mask_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.preferences.privacyMaskEnabled,
                            onCheckedChange = onTogglePrivacyMask,
                            modifier = Modifier.testTag("privacy_mask_switch")
                        )
                    }

                    if (posture != null) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = colors.outline.copy(alpha = 0.5f)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SecurityCheckRow(
                                label = stringResource(R.string.safeguard_overlay_title),
                                active = posture.antiOverlayShieldActive
                            )
                            SecurityCheckRow(
                                label = stringResource(R.string.safeguard_backup_title),
                                active = posture.backupsBlocked
                            )
                            SecurityCheckRow(
                                label = stringResource(R.string.safeguard_tls_title),
                                active = posture.tlsEnforced
                            )
                            SecurityCheckRow(
                                label = stringResource(R.string.safeguard_keystore_title),
                                active = posture.keystoreHardwareBacked
                            )
                            SecurityCheckRow(
                                label = stringResource(
                                    if (posture.deviceIntegrityClean) R.string.safeguard_integrity_clean
                                    else R.string.safeguard_integrity_warning
                                ),
                                active = posture.deviceIntegrityClean
                            )
                        }
                    }
                }
            }

            // Privacy, Encrypted Backup, Ghost Mode & Wealth Tools Hub
            item {
                val lastBackupLabel = remember(state.preferences.lastBackupTimestampMillis) {
                    if (state.preferences.lastBackupTimestampMillis <= 0L) "No .mintvault backup yet"
                    else "Last backup: ${DateUtils.formatShortDate(state.preferences.lastBackupTimestampMillis)}"
                }
                WealthCard(borderColor = colors.secondary.copy(alpha = 0.35f)) {
                    Text(
                        text = "PRIVACY, BACKUP & WEALTH TOOLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Privacy Dashboard
                    FilledTonalButton(
                        onClick = onOpenPrivacyDashboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_privacy_dashboard_button")
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Privacy Dashboard", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = if (state.preferences.offlineOnlyMode) "Offline Only Mode active · External requests blocked"
                                else "Offline mode, private alerts, FX & auth log",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Encrypted Backup
                    FilledTonalButton(
                        onClick = onOpenEncryptedBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_encrypted_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isBackupReminderDue) "Encrypted Local Backup · Due" else "Encrypted Local Backup (.mintvault)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = lastBackupLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Financial Tools & Assets
                    FilledTonalButton(
                        onClick = onOpenFinancialTools,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_financial_tools_button")
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wealth Tools & Assets", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "FIRE, mortgage simulator, dividends, gold & real estate",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Financial News RSS Reader
                    FilledTonalButton(
                        onClick = onOpenNews,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_news_button")
                    ) {
                        Icon(Icons.Rounded.Newspaper, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Financial News (RSS)", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = if (state.preferences.offlineOnlyMode) "Blocked while Offline Only Mode is active"
                                else "Bloomberg, WSJ, NY Times, Brussels Times & more",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Online-Only Currency Converter + History
                    FilledTonalButton(
                        onClick = onOpenFxConverter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_fx_button")
                    ) {
                        Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FX Rate Converter (Online)", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = if (state.preferences.offlineOnlyMode) "Blocked while Offline Only Mode is active"
                                else "Convert any 2 currencies & check historical rates",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = colors.outline.copy(alpha = 0.5f)
                    )

                    // Ghost Mode / Demo Mode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = if (state.isGhostMode) colors.tertiary else colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ghost Mode (Fictional Demo)",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = if (state.isGhostMode) "Active in isolated demo database. Screenshots allowed."
                                else "Explore with realistic sample data — real vault stays separate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.isGhostMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onResetGhostMode,
                                modifier = Modifier.weight(1f).testTag("settings_ghost_reset_button")
                            ) {
                                Text("Reset Demo")
                            }
                            FilledTonalButton(
                                onClick = onExitGhostMode,
                                modifier = Modifier.weight(1f).testTag("settings_ghost_exit_button")
                            ) {
                                Text("Exit Ghost Mode")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onEnterGhostMode,
                            modifier = Modifier.fillMaxWidth().testTag("settings_enter_ghost_button")
                        ) {
                            Text("Enter Ghost Mode")
                        }
                    }
                }
            }

            // Notifications Card
            item {
                WealthCard {
                    Text(
                        text = stringResource(R.string.notifications_section),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.expense_notifications_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.expense_notifications_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.preferences.expenseNotificationsEnabled,
                            onCheckedChange = { enable ->
                                requestNotificationToggle(enable, onToggleExpenseNotifications)
                            },
                            modifier = Modifier.testTag("expense_notifications_switch")
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = colors.outline.copy(alpha = 0.5f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.threshold_alerts_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.threshold_alerts_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.preferences.notificationsEnabled,
                            onCheckedChange = { enable ->
                                requestNotificationToggle(enable, onToggleNotifications)
                            },
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }

                    if (permissionDeniedNote) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.notification_denied_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.tertiary
                        )
                    }
                }
            }

            // Currency Selector (Compact Inline Dropdown for all 21 currencies)
            item {
                var currencyMenuExpanded by remember { mutableStateOf(false) }
                val selectedCurrency = state.preferences.displayCurrency
                val currentCurrencyName = selectedCurrency.localizedName(context)
                val currentRate = state.preferences.fxRatesPerUsd[selectedCurrency.code] ?: selectedCurrency.fallbackRatePerUsd
                val currentCurrencyLabel = if (selectedCurrency == SupportedCurrency.USD) {
                    "${selectedCurrency.code} (${selectedCurrency.symbol}) · $currentCurrencyName"
                } else {
                    "${selectedCurrency.code} (${selectedCurrency.symbol}) · $currentCurrencyName · 1 USD ≈ ${String.format(Locale.getDefault(), "%.2f", currentRate)}"
                }

                WealthCard {
                    Text(
                        text = stringResource(R.string.display_currency_section),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.display_currency_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .semantics { role = Role.DropdownList }
                                .clickable { currencyMenuExpanded = !currencyMenuExpanded }
                                .testTag("display_currency_dropdown")
                        ) {
                            OutlinedTextField(
                                value = currentCurrencyLabel,
                                onValueChange = {},
                                readOnly = true,
                                enabled = false,
                                singleLine = true,
                                label = { Text(stringResource(R.string.display_currency_dropdown_label)) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = if (currencyMenuExpanded) {
                                            Icons.Rounded.KeyboardArrowUp
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = stringResource(R.string.display_currency_dropdown_label)
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = colors.onSurface,
                                    disabledBorderColor = if (currencyMenuExpanded) colors.primary else colors.outline,
                                    disabledLabelColor = if (currencyMenuExpanded) colors.primary else colors.onSurfaceVariant,
                                    disabledTrailingIconColor = if (currencyMenuExpanded) colors.primary else colors.onSurfaceVariant,
                                    disabledContainerColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        AnimatedVisibility(
                            visible = currencyMenuExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, colors.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 300.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    SupportedCurrency.entries.forEachIndexed { index, currency ->
                                        val selected = selectedCurrency == currency
                                        val rate = state.preferences.fxRatesPerUsd[currency.code] ?: currency.fallbackRatePerUsd
                                        val localizedCurrencyName = currency.localizedName(context)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .background(
                                                    if (selected) colors.primaryContainer.copy(alpha = 0.35f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    currencyMenuExpanded = false
                                                    onSelectCurrency(currency)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                                .testTag("currency_option_${currency.code}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = currency.symbol.trim(),
                                                    style = NumericTextStyles.figureLarge,
                                                    color = if (selected) colors.primary else colors.onSurface,
                                                    modifier = Modifier.width(48.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = "${currency.code} · $localizedCurrencyName",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (selected) colors.primary else colors.onSurface
                                                    )
                                                    if (currency != SupportedCurrency.USD) {
                                                        Text(
                                                            text = "1 USD ≈ ${String.format(Locale.getDefault(), "%.2f", rate)} ${currency.code}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                            if (selected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = localizedCurrencyName,
                                                    tint = colors.primary
                                                )
                                            }
                                        }
                                        if (index < SupportedCurrency.entries.lastIndex) {
                                            HorizontalDivider(
                                                color = colors.outlineVariant.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Accounts & Local Privacy
            item {
                WealthCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.local_storage_title),
                            tint = colors.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.local_storage_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.local_storage_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = onManageAccounts,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.cash_and_debt))
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = stringResource(R.string.clear_data)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.clear_data))
                        }
                    }
                }
            }

            // Version Footer & Section 11 Dark Side Easter Egg (5 taps)
            item {
                var versionTapCount by remember { mutableIntStateOf(0) }
                val unlocked = state.preferences.darkSideUnlocked
                Surface(
                    onClick = {
                        val next = versionTapCount + 1
                        if (next >= 5) {
                            versionTapCount = 0
                            onUnlockDarkSide()
                        } else {
                            versionTapCount = next
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (unlocked) colors.surfaceVariant.copy(alpha = 0.55f) else Color.Transparent,
                    border = if (unlocked) BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("version_easter_egg_footer")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "MintVault v1.0.0.4 · Local-First · No Ads or Tracking",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                        if (unlocked) {
                            Text(
                                text = "Dark Side unlocked · Locally stored cookies only",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary
                            )
                        } else if (versionTapCount in 2..4) {
                            Text(
                                text = "${5 - versionTapCount} more taps...",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.clear_confirm_title)) },
            text = {
                Text(stringResource(R.string.clear_confirm_body))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    }
                ) {
                    Text(stringResource(R.string.clear_everything), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showPinSetupSheet) {
        SetupPinSheet(
            isChangingExisting = state.hasPinConfigured,
            onSavePin = onSaveVaultPin,
            onDismiss = { showPinSetupSheet = false }
        )
    }
}

@Composable
private fun SecurityCheckRow(
    label: String,
    active: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (active) colors.primary else colors.tertiary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (active) colors.onSurfaceVariant else colors.tertiary
        )
    }
}

@Composable
private fun ThemeModeCard(
    mode: AppThemeMode,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer.copy(alpha = 0.7f) else colors.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.primary else colors.outline
        ),
        modifier = modifier
            .heightIn(min = 56.dp)
            .testTag("theme_mode_${mode.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Split mini surface swatch showing background + card tone
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(mode.previewBg)
                    .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
            ) {
                if (mode == AppThemeMode.SYSTEM) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp)
                            .background(mode.previewCard)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(topStart = 4.dp))
                            .background(mode.previewCard)
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (mode == AppThemeMode.LIGHT || mode == AppThemeMode.SOFT_LIGHT) {
                        Color(0xFF1E293B)
                    } else if (mode == AppThemeMode.SYSTEM) {
                        colors.primary
                    } else {
                        Color(0xFFF8FAFC)
                    },
                    modifier = Modifier
                        .size(14.dp)
                        .align(Alignment.Center)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(mode.labelResId),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) colors.primary else colors.onSurface,
                    maxLines = 1
                )
                Text(
                    text = stringResource(mode.subtitleResId),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(mode.labelResId),
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AccentColorTile(
    accent: AppAccentColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent.swatchColor else colors.outline.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag("accent_color_${accent.key}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.swatchColor)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) colors.onSurface else colors.outline.copy(alpha = 0.3f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(accent.labelResId),
                        tint = if (accent == AppAccentColor.GOLD || accent == AppAccentColor.MINT || accent == AppAccentColor.TEAL) {
                            Color(0xFF0B0E11)
                        } else {
                            Color.White
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = stringResource(accent.labelResId),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}


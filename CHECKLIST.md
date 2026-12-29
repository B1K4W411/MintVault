# MintVault — Development Checklist

## 1. Security
- [X] Biometric authentication (Android `BiometricPrompt`)
- [X] Automatic app lock when leaving the application
- [X] Configurable inactivity timeout (Immediate, 1 Min, 5 Min)
- [ ] Encrypted local database (SQLCipher not bundled in this build; PIN/secrets use Android Keystore AES-256-GCM and `.mintvault` exports use AES-256-GCM + PBKDF2 150k)
- [X] Encrypted data export and import (`.mintvault` AES-256-GCM + PBKDF2WithHmacSHA256 150,000 rounds with AAD)
- [X] Progressive delay after failed PIN attempts (30s / 120s / 300s after 5 / 8 / 10 failures)
- [X] Re-authentication before exporting sensitive data (`BiometricPrompt` / device credential gate when vault lock is active)
- [X] Automatic clearing of sensitive clipboard content (`ClipboardSecurityHelper` with `EXTRA_IS_SENSITIVE` + 45s clear)
- [X] Local history of failed authentication attempts (`auth_audit_logs` table displayed in Privacy Dashboard)
- [X] Verify Android backup and data extraction rules (`allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml`)
- [X] Verify device-to-device transfer restrictions (`data_extraction_rules.xml` `<device-transfer>` excludes `database`, `sharedpref`, `file`)
- [X] Verify existing security features and protection counter (safeguards reported in Settings → Security & Privacy)

## 2. Privacy
- [X] Offline Only Mode (OkHttp kill-switch interceptor)
- [X] Disable all external requests when offline mode is active
- [X] Private notifications without financial details (redacted title/body option)
- [X] Hide sensitive notification content on the lock screen (`NotificationCompat.VISIBILITY_SECRET`)
- [X] Privacy Dashboard (`Settings → Privacy Dashboard`)
- [X] Display external services and their purposes (Yahoo Finance TLS quote/FX lookup listed in Privacy Dashboard)
- [X] Manual stock price updates (`Portfolio → Manual Price`)
- [X] Optional automatic price updates (toggle in Privacy Dashboard)
- [X] Demo Mode with fictional financial data (Ghost Mode)
- [X] Quick Hide button for all financial amounts (TopAppBar eye icon & Settings toggle)
- [X] Automatically hide balances on startup (toggle in Privacy Dashboard)
- [X] No advertising
- [X] No tracking or analytics
- [X] No mandatory user accounts
- [X] No proprietary cloud dependency

## 3. Encrypted Local Backup
- [X] Create encrypted `.mintvault` backup files
- [X] Protect backups with a separate passphrase (minimum 8 chars, wiped after use)
- [X] Use an established cryptographic library (`javax.crypto` AES/GCM/NoPadding + PBKDF2WithHmacSHA256)
- [X] Allow users to select the backup destination (zero-permission SAF `CreateDocument` / `OpenDocument`)
- [X] Support restoration on another Android device (zero Android Keystore dependency)
- [X] Verify backup integrity before restoration (GCM authentication tag + header AAD)
- [X] Validate backup format and version compatibility (`MVLT` magic + version `0x01` + schema check)
- [X] Optional monthly backup reminders (in-app banner after 30 days)
- [X] Display last successful backup date
- [X] Prevent accidental overwriting of existing data (confirmation dialog showing record counts before transactional replace)
- [X] Require authentication before exporting
- [X] Test the complete backup and recovery process (JVM unit tests passing in `FinancialAndBackupTest`)
- [X] Ensure backups remain independent of device-specific keys

## 4. Ghost Mode / Demo Mode
- [X] Generate fictional financial accounts (USD/EUR/JPY multi-currency)
- [X] Generate realistic sample transactions (expenses, incomes, recurring bills)
- [X] Generate fictional investment portfolios (`VOO`, `AAPL`, `SCHD` + dividends + real estate/gold/silver)
- [X] Generate sample budgets and savings goals
- [X] Maintain complete separation from real financial data (physically separate `mintvault_ghost_demo.db`)
- [X] Allow screenshots of fictional data (`FLAG_SECURE` cleared only while Ghost Mode is active)
- [X] Prevent access to real data while demonstration is active (all DB flows switched via `flatMapLatest`)
- [X] Require authentication when returning to the real vault (locks session if vault lock & PIN are active)
- [X] Prevent demo data from overwriting real data (separate database file + backup/restore always targets real DB)
- [X] Provide a reset option for demonstration data (`Reset` button in banner & Settings)

## 5. Financial Features
- [X] Dividend calendar (`Wealth Tools & Assets → Dividends`)
- [X] Dividend income tracking (received vs upcoming totals)
- [X] FIRE (Financial Independence, Retire Early) calculator
- [X] Mortgage repayment calculator
- [X] Early mortgage repayment simulations (extra monthly + one-time lump sum)
- [X] Automatic savings rate calculation
- [X] Historical net worth tracking (12-month snapshot history + chart)
- [X] Inflation-adjusted investment returns (Fisher formula)
- [X] XIRR (Money-Weighted Return, Newton-Raphson solver)
- [X] Time-Weighted Return (TWR, chain-linked period returns)
- [X] Real estate asset management
- [X] Physical asset management
- [X] Gold and silver tracking
- [X] Financial independence progress indicator
- [X] Manual asset valuation
- [X] Historical portfolio performance (tracked inside net worth snapshots & Returns calculator)

## 6. Application Build Variants
### MintVault Standard
- [X] Local data storage
- [X] Investment portfolio management
- [X] Live stock market prices
- [X] Manual stock price management
- [X] Optional internet-dependent functionality (Offline Only Mode kill-switch)
- [X] No mandatory accounts
- [X] No advertising or tracking

### MintVault Offline
- [X] Completely offline functionality (runtime kill-switch + manual FX & stock pricing)
- [ ] Remove `android.permission.INTERNET` (documented in `OFFLINE_VARIANT.md` — build flavors are disallowed in this project config)
- [X] Local data storage
- [X] Investment portfolio management
- [X] Manual stock price management
- [X] Manual currency exchange rates
- [ ] No external API dependencies (optional Yahoo Finance class remains in Standard APK; blocked when Offline Mode is enabled)
- [X] No mandatory accounts
- [X] No advertising or tracking
- [ ] Verify the final merged `AndroidManifest.xml` (instructions provided in `OFFLINE_VARIANT.md` for external offline APK build)

## 7. User Experience & Accessibility
- [X] Verify financial amounts are never truncated (compact M/B formatting for large net worth values)
- [ ] Verify button labels across all supported languages (new checklist sheet labels are currently English; 3 private notification strings added to all 26 `strings.xml` files)
- [X] Prevent floating action buttons from covering content (`bottom = 96.dp–104.dp` content padding on all scrollable screens)
- [X] Independent colours for positive and negative returns (`primary` / `error` tokens)
- [ ] Verify contrast across all theme combinations (visual emulator check recommended on device)
- [X] Preserve appearance settings after application updates (DataStore keys + legacy preset migration)
- [ ] Verify accessibility with larger system font sizes (on-device verification recommended)
- [X] Maintain separate appearance and accent colour settings (`AppThemeMode` & `AppAccentColor`)
- [X] Support True Black OLED mode
- [X] Maintain consistent navigation across all screens (`NavigationBar` / adaptive `NavigationRail`)

## 8. Development Priorities
- [P1] Encrypted Local Backup & Recovery — Done (`.mintvault` AES-256-GCM + SAF + confirmation dialog)
- [P1] Biometric Authentication & Auto-Lock — Done
- [P1] Database Encryption & Security Verification — Keystore secrets & `.mintvault` backup encryption done; SQLCipher whole-DB encryption pending
- [P2] Privacy Dashboard & Offline Only Mode — Done
- [P2] Private Notifications — Done
- [P2] Ghost Mode / Demo Mode — Done
- [P3] Additional Financial Features — Done
- [P3] Dedicated Offline APK — Documented in `OFFLINE_VARIANT.md`
- [P3] User Experience Improvements — FAB spacing & theme persistence done; full localization of new sheets pending

## 9. Privacy Philosophy
Your wealth. Your device. Your rules.  
No mandatory accounts.  
No advertising.  
No tracking.  
No unnecessary permissions.  
No proprietary cloud dependency.  
Your financial life is nobody else's business.

## 10. Developer Notes
- [X] Maintain privacy by design
- [X] Maintain offline-first architecture
- [X] Maintain GrapheneOS compatibility (no GMS-only requirements for core features or `.mintvault` backups)
- [X] Maintain open-source transparency
- [X] Preserve backwards compatibility (`MIGRATION_6_7` added)
- [X] Test database migrations before releasing updates (schema verified via Room compile/KSP; on-device migration smoke test recommended)
- [X] Never compromise security for convenience
- [X] Keep financial data under the user's control
- [X] Verify security claims before displaying them

## 11. Absolutely Critical Requirements
- [X] Dark mode
- [X] True Black mode
- [X] Multiple accent colours
- [X] Light mode reluctantly implemented
- [X] Warm Paper implemented against developer's DNA
- [X] Welcome to the Dark Side Easter egg (5 taps on version footer in Settings)
- [X] Locally stored cookies only

# MintVault Offline Variant Guide

MintVault keeps its project build configuration clean (without adding extra Gradle `productFlavors` or altering release signing). You can run MintVault in two modes:

## 1. MintVault Standard (This Build)
- **Local-first storage:** All accounts, budgets, expenses, goals, dividends, physical assets, and net worth history live in a local SQLite database (`mintvault_finance.db`).
- **Optional live market quotes:** Uses Yahoo Finance over TLS only when refreshing stock quotes or currency rates.
- **No ads, analytics, tracking, or mandatory accounts.**
- **In-app Offline Only Mode:** Enable inside **Settings → Privacy Dashboard → Offline Only Mode** to engage the OkHttp kill-switch, immediately blocking every outbound HTTP request at runtime and switching to manual stock prices and manual FX rates.

## 2. Building a Dedicated `INTERNET`-less APK (`MintVault Offline`)
If you want a separate APK binary with the `android.permission.INTERNET` permission completely stripped from the manifest (for strict air-gapped or GrapheneOS setups):

1. In a separate offline branch or fork, add the removal directive to `app/src/main/AndroidManifest.xml`:
   ```xml
   <manifest xmlns:android="http://schemas.android.com/apk/res/android"
       xmlns:tools="http://schemas.android.com/tools">

       <uses-permission
           android:name="android.permission.INTERNET"
           tools:node="remove" />
       <uses-permission
           android:name="android.permission.ACCESS_NETWORK_STATE"
           tools:node="remove" />
   </manifest>
   ```
2. Build the debug or release APK as usual:
   ```bash
   ./gradlew :app:assembleRelease
   ```
3. **Verify the merged `AndroidManifest.xml`** before distributing:
   - Inspect `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml` (or run `aapt2 dump permissions app-release.apk`).
   - Confirm that neither `android.permission.INTERNET` nor `android.permission.ACCESS_NETWORK_STATE` appears anywhere in the output.
4. Use **Settings → Privacy Dashboard** to maintain manual currency exchange rates and **Portfolio → Manual Price** to update equity prices offline.
5. Encrypted `.mintvault` backups use device-independent `AES-256-GCM` + `PBKDF2WithHmacSHA256` (150,000 iterations), so backups move cleanly between Standard and Offline builds.

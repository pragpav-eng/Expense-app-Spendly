# Expense-app-Spendly

This is a finance management pocket app.

An offline, privacy-first expense manager for Android, built with Kotlin and Jetpack Compose.

<p>
  <img src="screenshots/01-Home.png" width="200" />
  <img src="screenshots/07-Tx.png" width="200" />
  <img src="screenshots/05-Reports.png" width="200" />
  <img src="screenshots/03-Accounts.png" width="200" />
</p>

## Features

- Accounts (bank, cash, wallet, credit card) with balances and monthly sparklines
- Expense / income / transfer entry with calculator input, categories, labels, payee, place, attachments
- Customisable bento home: budgets, goals, lend & borrow, loans (EMI), recurring, assets, bill splitter, analytics, weekly, last 30 days, people, places
- Calendar heatmap, cash-flow trend, reports with insights and category breakdown
- Search with filters, sorting and CSV export
- People ledger (gave vs. got back → running balance)
- Bank SMS auto-detect (opt-in) with a review inbox
- Light / dark / system theme, hide amounts

## Security

- No `INTERNET` permission — data never leaves the device
- SQLCipher (AES-256) encrypted database; key wrapped by the Android Keystore
- Biometric / device-PIN app lock, screenshot blocking (`FLAG_SECURE`)
- Android cloud / ADB backups disabled; in-app backups are password-encrypted (PBKDF2 + AES-GCM)
- SMS: only bank sender IDs are parsed, OTPs/promos ignored, raw message text never stored

## Build

Requirements: JDK 17+ and Android SDK (platform `android-37.1`).

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # minified release APK
```

Supports Android 8.0 (API 26) and newer.

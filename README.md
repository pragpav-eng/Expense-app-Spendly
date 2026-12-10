<div align="center">

# Pana: Expense Tracker

<sub><i>Pana (पण) was an ancient Indian coin.</i></sub>

**A finance management pocket app — offline, encrypted, and built for how you actually spend.**

Track expenses, income and transfers across all your accounts, set budgets and goals, settle up with friends,
and let Pana pick up bank SMS for you — without your data ever leaving your phone.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Offline](https://img.shields.io/badge/Internet%20permission-none-0F766E)
![Encrypted](https://img.shields.io/badge/Database-AES--256-C6F36B?labelColor=0B1115)

<br/>

<img src="screenshots/home-dark.png" width="200" alt="Home" />&nbsp;
<img src="screenshots/add-transaction.png" width="200" alt="Add transaction" />&nbsp;
<img src="screenshots/reports.png" width="200" alt="Reports" />&nbsp;
<img src="screenshots/wallets.png" width="200" alt="Wallets" />

</div>

---

## Contents

- [Highlights](#highlights)
- [Screenshots](#screenshots)
- [Features](#features)
- [Privacy & security](#privacy--security)
- [Installation guide](#installation-guide)
  - [Install on your phone](#1-install-on-your-phone)
  - [First-time setup](#2-first-time-setup)
  - [Updating](#3-updating)
  - [Build from source](#build-from-source)
- [Using Pana](#using-spendly)
- [Troubleshooting](#troubleshooting)
- [Tech stack](#tech-stack)
- [Project structure](#project-structure)
- [License](#license)

---

## Highlights

- **Everything in one place** — bank accounts, cash, wallets and credit cards with live balances.
- **Bento home screen** — drag, drop and toggle the tiles you care about.
- **Smart SMS detection** — bank debit/credit alerts become one-tap transactions (opt-in, on-device).
- **People ledger** — see who owes whom at a glance: *gave − got back = balance*.
- **Private by design** — no internet permission, encrypted database, fingerprint lock.

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="screenshots/home-dark.png" width="230"/><br/><b>Home</b><br/><sub>Balance ring, bento overview</sub></td>
    <td align="center"><img src="screenshots/home-light.png" width="230"/><br/><b>Home · light theme</b><br/><sub>System / light / dark</sub></td>
    <td align="center"><img src="screenshots/add-transaction.png" width="230"/><br/><b>Add transaction</b><br/><sub>Calculator amount, bubbles, chips</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/wallets.png" width="230"/><br/><b>Wallets</b><br/><sub>Card-style accounts with trends</sub></td>
    <td align="center"><img src="screenshots/account-details.png" width="230"/><br/><b>Account details</b><br/><sub>Daily · weekly · monthly · yearly</sub></td>
    <td align="center"><img src="screenshots/reports.png" width="230"/><br/><b>Reports</b><br/><sub>Cash flow, insights, categories</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/search.png" width="230"/><br/><b>Search</b><br/><sub>Filters, sorting, CSV export</sub></td>
    <td align="center"><img src="screenshots/analytics.png" width="230"/><br/><b>Analytics</b><br/><sub>Spending score & habits</sub></td>
    <td align="center"><img src="screenshots/calendar.png" width="230"/><br/><b>Calendar heatmap</b><br/><sub>Spend intensity by day</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/budgets.png" width="230"/><br/><b>Budgets</b><br/><sub>Weekly / monthly / yearly limits</sub></td>
    <td align="center"><img src="screenshots/lend-borrow.png" width="230"/><br/><b>Lend & borrow</b><br/><sub>Track repayments</sub></td>
    <td align="center"><img src="screenshots/people.png" width="230"/><br/><b>People</b><br/><sub>Who owes whom</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/loans.png" width="230"/><br/><b>Loans</b><br/><sub>EMI calculator & progress</sub></td>
    <td align="center"><img src="screenshots/sms-inbox.png" width="230"/><br/><b>Detected from SMS</b><br/><sub>Review before adding</sub></td>
    <td align="center"><img src="screenshots/customize.png" width="230"/><br/><b>Customize home</b><br/><sub>Drag to reorder, toggle tiles</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/settings.png" width="230"/><br/><b>Settings & security</b><br/><sub>App lock, SMS, manage data</sub></td>
    <td align="center"><img src="screenshots/onboarding.png" width="230"/><br/><b>Welcome</b><br/><sub>Name & currency</sub></td>
    <td align="center"><img src="screenshots/app-lock.png" width="230"/><br/><b>App lock</b><br/><sub>Fingerprint / PIN</sub></td>
  </tr>
</table>

<details>
<summary><b>See the full home screen (scroll)</b></summary>
<br/>
<img src="screenshots/home-full.png" width="320" alt="Full home screen" />
</details>

> Screenshots use sample data.

---

## Features

**Money tracking**
- Expense, income and transfer entries with date, time, notes and photo/PDF attachments
- Calculator input — type `250+120` straight into the amount
- Categories (with custom icons & colours), labels, payee, place
- "Exclude from stats" for one-off items that shouldn't skew reports
- Quick-add templates and recurring transactions (rent, salary, subscriptions)

**Accounts**
- Bank, cash, wallet, credit card and investment accounts
- Live balances, this-month vs last-month sparklines, per-account history

**Planning**
- Budgets per category (weekly / monthly / yearly) with progress rings
- Savings goals with targets and deadlines
- Loans with automatic EMI calculation and payment tracking
- Assets (gold, FDs, stocks, property…) for net worth
- Bill splitter — split equally and tick people off as they pay

**People**
- Lend & borrow records with repayment tracking
- People ledger: running balance per person (*owes you* / *you owe* / *settled up*)

**Insights**
- Cash-flow trend (this month vs last month vs projected)
- Calendar heatmap, weekly bars, last-30-days spend
- Reports: savings rate, daily average, biggest day, top category, largest expense
- Spending score and "days under average" streak

**Convenience**
- Bank SMS auto-detect with a review inbox
- Search across everything with filters and sorting
- CSV export (opens in Excel / Google Sheets)
- Customisable home screen, light / dark / system theme, hide amounts
- Currencies: INR (with lakh/crore formatting), USD, EUR, GBP, AED, SGD, JPY, AUD, CAD

---

## Privacy & security

Pana reads bank SMS, so it is built to be trustworthy by default.

| Protection | What it means |
|---|---|
| **No internet permission** | The app physically cannot send data anywhere. There are no accounts, ads or analytics. |
| **Encrypted database** | All data is stored with SQLCipher (AES-256). The key is generated on the device and protected by the Android Keystore. |
| **App lock** | Fingerprint, face or device PIN. Re-locks after 30 seconds in the background. |
| **Screenshot blocking** | On by default — hides the app in Recents and from screen recordings. |
| **No cloud backup** | Android auto-backup and ADB backup are disabled. |
| **Encrypted backups** | Your manual backups are protected with your password (PBKDF2 + AES-256-GCM). |
| **Safe SMS handling** | Only messages from bank sender IDs (e.g. `VM-HDFCBK`) are read. Personal numbers, OTPs and promotions are ignored. The message text is **never stored** — only the amount, type, merchant and last 4 digits. Nothing is added without your confirmation. |
| **Private attachments** | Receipts are copied into the app's private storage. |

### Permissions

| Permission | Why | When |
|---|---|---|
| `READ_SMS`, `RECEIVE_SMS` | Detect bank transactions | Only if you turn on **Detect bank SMS** |
| `POST_NOTIFICATIONS` | "New transaction detected" alert (Android 13+) | With SMS detection |
| `USE_BIOMETRIC` | App lock | Only if you turn on **App lock** |

---

## Installation guide

**Requirements:** an Android phone running **Android 8.0 or newer**.

### 1. Install on your phone

1. **Get the APK**
   - Download `Pana.apk` from this repository's **[Releases](../../releases)** page, **or**
   - [build it yourself](#build-from-source) (`app/build/outputs/apk/release/app-release.apk`).
2. **Copy it to your phone** — WhatsApp it to yourself as a *document*, use Google Drive / email, or plug in a USB cable and copy it into the **Download** folder.
3. **Open the APK** on your phone (from Files / Downloads / WhatsApp).
4. **Allow installs from this source** when Android asks:
   *Settings → Allow from this source → back*.
5. Tap **Install**.
   If **Google Play Protect** warns about an unknown developer, tap **More details → Install anyway** — this is normal for apps not installed from the Play Store.
6. Tap **Open**.

<details>
<summary><b>Phone-specific notes (Xiaomi, Samsung, Oppo/Vivo/Realme)</b></summary>

- **Xiaomi / Redmi / Poco (MIUI / HyperOS):** MIUI may offer to scan the app first — let it scan or tap *Install anyway*. Installing over a USB cable with `adb` additionally needs *Developer options → Install via USB*, which requires a SIM card and a Mi account; installing the APK from the file manager does **not**.
- **Samsung:** if *Auto Blocker* is on (*Settings → Security and privacy*), turn it off temporarily to install.
- **Oppo / Realme / Vivo:** you may need to confirm with your lock-screen password and allow the file manager to install apps.

</details>

### 2. First-time setup

1. Enter your **name** and pick your **currency**, then tap **Get started**.
2. Add your accounts: **Wallets → New**. Optionally enter the **last 4 digits** of the account/card so SMS transactions are matched automatically.
3. *(Recommended)* Turn on **App lock**: tap your avatar → **Settings & security → App lock**. Your phone must have a screen lock set up.
4. *(Optional)* Turn on **Detect bank SMS** in the same screen. Pana explains what it reads, then asks for permission and scans the last 30 days.

### 3. Updating

Install the new APK over the existing one — **your data is kept**.
Before big updates it's good practice to make a backup: avatar → **Data & backup → Create encrypted backup**.

> **Note:** an update only installs over the old version if both are signed with the same key. If Android says the app *conflicts with an existing package*, back up, uninstall, install the new APK, then restore the backup.

---

### Build from source

<details open>
<summary><b>Prerequisites</b></summary>

| Tool | Version |
|---|---|
| JDK | 17 or newer (21 recommended) |
| Android SDK | Platform **android-37.1**, Build-Tools 36+ |
| Gradle | provided by the wrapper (`gradlew`) |

The easiest way to get the SDK is **[Android Studio](https://developer.android.com/studio)** (open the project and it installs everything). For a command-line-only setup, install the [Android command-line tools](https://developer.android.com/studio#command-line-tools-only).

> **Windows tip:** put the Android SDK in a path **without spaces** (e.g. `C:\Android\sdk`).

</details>

**1. Clone**

```bash
git clone https://github.com/pragpav-eng/Expense-app-Spendly.git
cd Expense-app-Spendly
```

**2. Point Gradle at your SDK** — create `local.properties` in the project root (Android Studio does this automatically):

```properties
# Windows
sdk.dir=C\:\\Android\\sdk
# macOS / Linux
# sdk.dir=/Users/you/Library/Android/sdk
```

**3. Build**

```bash
# Windows
gradlew.bat assembleRelease
# macOS / Linux
./gradlew assembleRelease
```

| Build | Output | Use |
|---|---|---|
| `assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` | Development, readable crash logs |
| `assembleRelease` | `app/build/outputs/apk/release/app-release.apk` | Everyday use — smaller and faster |

> The release build is currently signed with the local debug key so it can be side-loaded. Before publishing to the Play Store, create a release keystore and configure `signingConfigs`.

**4. Install directly over USB (optional)**

1. On the phone: *Settings → About phone →* tap **Build number** 7 times, then enable **Developer options → USB debugging**.
2. Connect the phone, accept the **Allow USB debugging?** prompt.
3. Run:

```bash
adb devices                         # your phone should be listed as "device"
adb install -r app/build/outputs/apk/release/app-release.apk
```

Or simply press **Run ▶** in Android Studio.

---

## Using Pana

| I want to… | Do this |
|---|---|
| Add a transaction | Tap the lime **+** in the bottom bar |
| Re-use a frequent entry | Home → **Quick add** bubbles (create with *Save as quick-add template*) |
| Record that a friend paid me back | Add an **Income**, set **Details → Payee** to that person |
| Record a loan EMI | Add an **Expense**, set **Details → Loan EMI** (amount fills in) |
| Rearrange the home screen | Home → **tune** icon (top right) → drag tiles, toggle on/off |
| Review SMS transactions | Home → lime **SMS** badge → **Review & add** |
| Hide balances in public | Tap the eye icon on the balance card |
| Back up / move to a new phone | Avatar → **Data & backup → Create encrypted backup**; on the new phone → **Restore** |
| Export to Excel | Avatar → **Export CSV**, or the share icon in Search |

---

## Troubleshooting

| Problem | Fix |
|---|---|
| **"App not installed"** | An older version signed with a different key is installed. Back up, uninstall, reinstall, restore. |
| **`INSTALL_FAILED_USER_RESTRICTED`** (Xiaomi, via adb) | Enable *Developer options → Install via USB*, or install the APK from the file manager instead. |
| **App lock can't be enabled** | Set up a screen lock (PIN / pattern / fingerprint) in your phone settings first. |
| **No SMS transactions detected** | Check that SMS permission is allowed (*App info → Permissions*), and that the alerts come from a bank sender ID, not a 10-digit phone number. |
| **Can't take a screenshot** | That's the *Block screenshots* protection — turn it off in Settings if you need to. |
| **Forgot backup password** | Backups can't be decrypted without it — this is by design. Create a new backup. |

---

## Tech stack

| Area | Library |
|---|---|
| Language | Kotlin 2.4 (AGP 9 built-in Kotlin) |
| UI | Jetpack Compose, Material 3, Navigation Compose (type-safe routes) |
| Storage | Room 2.8 + SQLCipher 4.20, DataStore Preferences |
| Security | Android Keystore, AndroidX Biometric, PBKDF2 / AES-GCM |
| Background | WorkManager (recurring transactions) |
| Serialization | kotlinx.serialization (backups) |
| Charts | Custom Canvas charts (trend, heatmap, donut, bars, sparklines) |
| Fonts | Plus Jakarta Sans & Space Grotesk (SIL Open Font License, bundled) |
| Build | Gradle 9.9, AGP 9.5, KSP · compileSdk 37.1 · minSdk 26 |

---

## Project structure

```
app/src/main/java/com/spendly/app/
├── data/          Room entities & DAO, repository, settings, stats engine
├── security/      Keystore key manager, backup encryption, app lock
├── sms/           SMS parser, receiver, inbox scanner
├── work/          Recurring transactions worker
├── util/          Money formatting & calculator, dates, CSV export
└── ui/
    ├── theme/         Colours, typography
    ├── components/    Cards, charts, dialogs, transaction rows
    ├── nav/           Routes, app shell & floating dock
    └── screens/       home, accounts, transaction, reports, search,
                       insights, manage, settings, sms
```

---

## License

No license has been chosen yet — all rights reserved by the author.
Bundled fonts are licensed under the [SIL Open Font License 1.1](https://openfontlicense.org).

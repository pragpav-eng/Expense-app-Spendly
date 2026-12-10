# Pana: Play Console answer sheet

What to select on each Play Console form for **Pana: Expense Tracker** (`com.pana.expensetracker`, version 1.0.0).
Google renames and rewords these forms from time to time. If a question looks different, pick the option that matches the facts at the bottom of this page.

---

## 1. Create app

| Field | Answer |
|---|---|
| App name | `Pana: Expense Tracker` |
| Default language | English (United States) or English (India) |
| App or game | **App** |
| Free or paid | **Free** (can't be changed to paid later) |
| Declarations | Tick both (Developer Program Policies, US export laws) |

## 2. App content (Policy → App content)

| Section | Answer | Why |
|---|---|---|
| **Privacy policy** | Public URL of `docs/privacy-policy.html` (or your Google Sites page) | Required for every app |
| **App access** | *All functionality is available without special access* | No login or account |
| **Ads** | *No, my app does not contain ads* | |
| **Content rating** | Fill in the questionnaire (section 3) | |
| **Target audience** | **18 and over** only | Finance app; avoids the stricter Families rules |
| **News app** | No | |
| **Data safety** | See section 4 | |
| **Government app** | No | |
| **Financial features** | Yes. Choose the *personal finance / budgeting / money management* option. **Don't** select banking, loans, payments, money transfer, insurance, trading or crypto | Pana only records what you enter; it never moves or lends money |
| **Health** | No / not a health app | |
| **Permissions declarations** | None needed | The Play build has no SMS, call log, location, accessibility or foreground-service permissions |

## 3. Content rating questionnaire (IARC)

- **Email:** your support email
- **Category:** *All other app types* (utility / productivity)
- Violence, fear, sexuality, crude humour, bad language, drugs/alcohol/tobacco: **No** to all
- Gambling or simulated gambling: **No**
- Users can interact or exchange content with each other: **No**
- Shares the user's current physical location with other users: **No**
- Digital goods or in-app purchases: **No**
- Unrestricted internet / web browsing: **No**

Expected result: **Everyone / PEGI 3 / IARC 3+**.

## 4. Data safety

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |

That's the whole form. Pana never sends anything off the device: it has no internet permission. Google's definition of *collected* is data transmitted off the device, so processing data only on the phone (encrypted storage, shared text, CSV import) doesn't count as collection.

The listing will then show **"No data collected"** and **"No data shared with third parties"**.

> Keep this accurate. If a future version ever adds internet sync, analytics or crash reporting, this form **must** be updated before that version is released.

## 5. Store settings

| Field | Answer |
|---|---|
| App category | **Finance** |
| Tags | Budgeting, Expense tracking, Personal finance, Money management, Savings |
| Email | your support email |
| Website / phone | optional |
| External marketing | your choice (lets Google promote the app outside Play) |

## 6. Main store listing

Texts: `docs/play-store/listing.md`. Graphics: `docs/play-store/graphics/`.

## 7. App signing

- Leave **Play App Signing** on (the default). Google keeps the final signing key.
- Upload `app/build/outputs/bundle/playRelease/app-play-release.aab`. It's signed with your **upload key**:
  `C:\Android\keys\spendly-upload.jks` (SHA-256 `91:9C:3A:5F:D0:A4:BD:3A:F9:06:93:57:22:13:C1:B6:6D:5C:65:BE:72:1F:69:65:71:05:2F:A6:2F:C1:29:C7`).
- If the upload key is ever lost, Play Console → *App integrity* lets you request an upload-key reset.

## 8. Testing → Closed testing (required first for new personal accounts)

1. *Testing → Closed testing → Create track* (or use the default *Alpha*).
2. *Testers*: create an email list with **at least 12** Google accounts (friends and family on Android).
3. Upload the `.aab`, add the release notes from `listing.md`, then **Review → Start rollout**.
4. Send testers the **opt-in link**. Each one must accept it and keep the app installed.
5. Keep the test running **14 days in a row** with 12+ opted-in testers.
6. Then *Dashboard → Apply for production*. Google asks a few questions about the test (who tested, what feedback you got, what you changed). Answer honestly and specifically.

## 9. Pricing & distribution

- Price: **Free**
- Countries: start with **India**, or all countries (the app supports 9 currencies)
- Devices: phones (tablets work but aren't specially optimised)

---

### Facts to fall back on if a question is worded differently

- No account, no login, no server, **no internet permission**.
- All data is stored encrypted on the device; nothing is transmitted off the device.
- No ads, no analytics, no third-party SDKs that collect data.
- Permissions: biometric (optional app lock), receive-boot + wake-lock (recurring entries). **No SMS** in the Play build.
- Data leaves the phone only through user-initiated export or password-encrypted backup.
- Intended for adults (18+). Free, with no in-app purchases.

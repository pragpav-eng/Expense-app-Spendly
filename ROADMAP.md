# Pana Roadmap

Where Pana is today and what's left before daily use, sharing, and the Play Store.
Tick items off (`[x]`) as they're done.

| Goal | Readiness (27 Nov 2026) |
|---|---|
| Daily use on my own phone | ~75% |
| Share the APK with friends | ~55% |
| Publish on Google Play | ~35% |

---

## ✅ Done

- [x] Every feature from the reference app: accounts, transactions, budgets, goals, lend & borrow, loans, recurring, assets, bill splitter, labels, categories, people, places, templates, reports, analytics, calendar heatmap, trend, search, CSV export, customisable home
- [x] Original design, distinct from the reference app (bento home, floating dock, Teal + Lime theme, custom fonts)
- [x] Security: no internet permission, encrypted database (SQLCipher with an Android Keystore key), app lock, screenshot blocking, password-encrypted backups, no Android cloud backup
- [x] Opt-in bank SMS detection with a review inbox
- [x] People ledger (gave − got back = balance)
- [x] Dark-mode text and chip spacing fixes
- [x] GitHub repo, README with screenshots and installation guide

---

## Phase 1: Safe for daily use

Goal: I can trust the app with my real money data.

**Test on a real phone (Redmi)**
- [ ] Backup → restore round trip (most important)
- [ ] SMS detection with my own banks' real messages
- [ ] App lock: lock, unlock, re-lock after 30 seconds
- [ ] Recurring transactions get created on their due date
- [ ] Attachments: add and open a photo / PDF
- [ ] Test the **release** build, not only debug (minification can break things)
- [ ] Check light mode, large font size and a small screen

**Data safety fixes**
- [ ] If the encryption key is ever lost, show a "Restore from backup" screen instead of crashing
- [ ] Database migration for every future database change (never lose data on update)
- [ ] Reminder to make a backup (e.g. every 2 weeks)

**Quality**
- [ ] Automated tests: money formatting, SMS reader, balance calculations, backup encryption
- [ ] Permanent signing key, so updates always install over the old version

---

## Phase 2: Play-friendly SMS alternatives

Goal: the Play Store version works well **without** the SMS permission.

- [ ] **Share to Pana:** long-press a bank SMS → Share → Pana → pre-filled transaction (no permission needed)
- [ ] **Bank statement import:** CSV / Excel import with duplicate detection and category suggestions
- [ ] **Two build versions from one codebase**
  - [ ] *Play* version: no SMS permission, with Share to Pana and statement import
  - [ ] *Pana+* APK: everything, including automatic SMS detection
- [ ] Publish the Pana+ APK on GitHub Releases

---

## Phase 3: Google Play launch

- [ ] Check the name "Pana" isn't already taken on Play
- [ ] Create the upload key and build the `.aab` app bundle
- [ ] Privacy policy page (can be hosted on GitHub): "no data collected or shared"
- [ ] Play Console forms: Data safety, Financial features, content rating
- [ ] Store listing
  - [ ] Proper launcher icon (512 px)
  - [ ] Feature graphic (1024 × 500)
  - [ ] Phone screenshots (already available in `screenshots/`)
  - [ ] Short and full description
- [ ] Closed testing with ~12 testers for 14 days (required for new personal developer accounts)
- [ ] Release to production

---

## Phase 4: Automatic SMS on Play (optional, runs in parallel)

- [ ] Submit the SMS permissions declaration ("SMS-based money management")
  - [ ] Written justification: core feature, opt-in, processed on-device, raw text never stored
  - [ ] Short demo video of the SMS flow
- [ ] If approved: enable automatic SMS detection in the Play version

> Note: no "workarounds" (OTP tricks, hidden access). They get apps rejected or the developer account banned.

---

## Phase 5: Shared bill splitting with friends

Goal: split a bill (e.g. ₹1,000 between 3 friends); when someone pays, everyone sees the amount go down.
Today the splitter only works on my own phone. Decide between B and C after A is done.

**A. Better splitter, still offline (~1–2 days)**
- [ ] Unequal splits: by amount, percentage or shares
- [ ] Choose who paid; several bills per group; simplified "who owes whom"
- [ ] "Pay your share" UPI button (opens GPay / PhonePe with the amount filled in)
- [ ] Send each friend their share and reminders over WhatsApp
- [ ] Link split participants to the People ledger

**B. Sync between friends, no server (~3–5 days)**
- [ ] Share a split as a QR code / link; friends with Pana import it
- [ ] Payments shared back as updates; everyone's copy shows the reduced amount
- [ ] Stays 100% offline and private (updates are passed by hand, not live)

**C. Live groups (~3–5 weeks), adds internet to the app**
- [ ] Phone-number + OTP login, groups, live updates and "X paid" notifications
- [ ] Backend (e.g. Firebase / Supabase), opt-in only
- [ ] End-to-end encryption, so the server can't read group data
- [ ] Update the privacy policy and Play data-safety answers (no longer "no data collected")

---

## Later / ideas

- [ ] "Share crash log" button (privacy-friendly crash reports, since the app is offline)
- [ ] Account Aggregator (RBI) integration for automatic bank data. Needs an online version and a regulated partner (e.g. Setu, Finvu)
- [ ] More languages (Hindi, Kannada, …)
- [ ] Accessibility pass (screen reader labels, contrast)
- [ ] Tablet / large-screen layout

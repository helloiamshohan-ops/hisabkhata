# হিসাবখাতা (HisabKhata)

Offline-first Bangla financial management Android app for everyday people, shopkeepers, small businesses, families, and individuals in Bangladesh.

Track shop dues (দোকানের বাকি), daily purchases on credit, money lent and borrowed (ধার দেওয়া / ধার নেওয়া), receivables and payables (পাওনা / দেনা), and daily income and expenses (আয় / খরচ) — in natural Bangla, with reminders, reports, export, and backup. No account, no ads, no analytics, no internet permission: your financial records stay on your phone.

Repository: https://github.com/helloiamshohan-ops/hisabkhata

**Developed by Shohan Khan** · helloiamshohan@gmail.com
Developed with care by Shohan Khan.

## Features

- **মূলপাতা (Dashboard):** greeting and Bangla date, period filter (আজ / এই সপ্তাহ / এই মাস / এই বছর), hero নেট নগদ প্রবাহ card with আয়/খরচ, দোকানে বাকি, পাওনা, দেনা, ধার দেওয়া/নেওয়া as separate figures, 8 quick actions, last-7-days expense chart from real data, upcoming/overdue payments, monthly insights, recent transactions.
- **খাতা (Ledgers):** multiple shops with multi-item daily purchases (quantity × unit price), partial/excess payments (excess shown as জমা credit, never discarded), opening balances; people with lent/borrowed kept strictly separate, plus other receivables/payables, due dates, full history per shop/person.
- **আয় ও খরচ:** seeded Bangla categories plus custom categories, payment-method labels (নগদ, বিকাশ, নগদ অ্যাকাউন্ট, রকেট, ব্যাংক, অন্যান্য — record-keeping labels only, no payment-service integration).
- **লেনদেন:** unified searchable, filterable, sortable history; edit/delete with confirmation; balances always recalculated from ledger entries.
- **প্রতিবেদন:** daily/weekly/monthly/yearly reports, income-vs-expense bars, expense donut with total in center, text equivalents for accessibility.
- **মনে করিয়ে দেওয়া:** reminders via WorkManager with notification channel, runtime permission handling, 0/1/3/7-day advance options. Delivery is inexact, as Android permits.
- **Export/backup:** CSV (UTF-8 with BOM), JSON backup/restore (version check + UUID de-duplication), PDF report with embedded Bangla font — all through the Storage Access Framework.
- **Settings:** user name, light/dark/system theme, Bangla/English numerals, Saturday week start (configurable), optional PIN app lock (salted hash; does not encrypt the database), অ্যাপ সম্পর্কে with developer credit and clickable email.

## Financial rules

- Money is stored as integer poisha (`Long`), never floating point. ৳১০০.৫০ = ১০০৫০ poisha.
- Balances are always derived from ledger transactions, never stored totals.
- Shop due = purchases − payments. Shop purchases count as expense; shop payments are not double-counted as expense.
- Income totals count income only. Loan recovery and borrowed money are never income; repayments are never ordinary expense.
- Lent, borrowed, other receivable, and other payable balances are maintained separately per person.
- Bangla numerals with lakh grouping (৳১,৭০০) by default; amount input accepts Bangla and English digits. Timezone Asia/Dhaka, Bangla dates.

## Tech stack

Kotlin, Jetpack Compose + Material 3, Room (SQLite), DataStore, WorkManager, Coroutines/Flow, Gradle Kotlin DSL. Single app module with `data/`, `domain/`, `ui/` packages; Repository + ViewModel + StateFlow.

Documented deviations from a textbook stack, chosen for build reliability: manual dependency injection instead of Hilt, explicit navigation state instead of Navigation Compose, custom Compose Canvas charts, `org.json` instead of the Serialization plugin, initials avatars instead of an image library.

- minSdk 26 (Android 8.0), compile/target SDK 35, version 1.0.0
- Font: Hind Siliguri (Regular/Medium/SemiBold/Bold), SIL Open Font License — see `FONT-LICENSE-OFL.txt`

## Build

Requirements: JDK 17, Android SDK platform 35 + build-tools 35.0.0.

```bash
./gradlew testDebugUnitTest   # 53 unit tests
./gradlew assembleDebug       # debug APK
./gradlew assembleRelease     # release APK (signing below)
```

Binary assets note: the Hind Siliguri TTFs (`app/src/main/res/font/`) and `gradle/wrapper/gradle-wrapper.jar` are binary files. If they are missing from your checkout (for example, a text-only snapshot), fetch them first — the GitHub Actions workflow does this automatically:

```bash
mkdir -p app/src/main/res/font gradle/wrapper
base=https://github.com/google/fonts/raw/main/ofl/hindsiliguri
curl -L $base/HindSiliguri-Regular.ttf  -o app/src/main/res/font/hind_siliguri_regular.ttf
curl -L $base/HindSiliguri-Medium.ttf   -o app/src/main/res/font/hind_siliguri_medium.ttf
curl -L $base/HindSiliguri-SemiBold.ttf -o app/src/main/res/font/hind_siliguri_semibold.ttf
curl -L $base/HindSiliguri-Bold.ttf     -o app/src/main/res/font/hind_siliguri_bold.ttf
curl -L https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar \
  -o gradle/wrapper/gradle-wrapper.jar
```

### Release signing

Release signing is configured through environment variables so no secrets live in the repo:

```bash
export HISAB_KEYSTORE=/path/to/your.keystore
export HISAB_KEYSTORE_PASSWORD=...
export HISAB_KEY_ALIAS=...
export HISAB_KEY_PASSWORD=...
./gradlew assembleRelease
```

Generate your own keystore for publishing. Never commit a keystore or passwords. Note: an APK signed with a different key cannot update an installed build signed with another key.

## Install

Copy the release APK to an Android 8.0+ phone, open it, and allow “install unknown apps” for your file manager if prompted. The debug build uses applicationId `com.hisabkhata.app.debug`, so both can coexist.

## Database overview

Room entities: `Shop`, `Person`, `Category`, `LedgerTransaction`, `TransactionItem`, `Reminder`, `AuditLog` — with foreign keys, indices, and a UUID per record for backup de-duplication. Settings/profile live in DataStore. Schema version 1; no destructive fallback. Cloud backup and device transfer of financial data are disabled via data extraction rules.

## Privacy

Offline-first. No mandatory account, no advertising or analytics SDKs, no `INTERNET` permission, no transmission of financial records. Exported/backup files go only where you choose through the system file picker.

## Known limitations

- Not yet verified on a physical device by the maintainers; instrumented tests are included as source.
- PIN lock is an app-level lock; it does not encrypt the database. No biometric unlock yet.
- Reminder delivery is inexact within Android platform constraints.
- Screenshots: TODO for maintainers (none are claimed until actually captured).

See `AUDIT.md` for the criterion-by-criterion audit with evidence and residual risks.

## Contributing

See `CONTRIBUTING.md`. Please keep the UI in natural Bangla, money in integer poisha, and balances derived from ledger entries. Run `./gradlew testDebugUnitTest` before submitting.

## License

MIT — see `LICENSE`. Third-party: Hind Siliguri font under SIL OFL 1.1 (`FONT-LICENSE-OFL.txt`); AndroidX/JetBrains libraries under Apache 2.0.

# HISABKHATA — Audit Report

Honest audit against the specification's acceptance criteria (section 26)
plus later additions. This document does **not** claim 100/100 perfection:
absolute perfection cannot be truthfully certified, especially without
on-device testing. Scores below are evidence-based.

## Audit rounds

### Round 1 — functional / code audit (before first successful build)
Findings and fixes:
1. **Unit test expectation error** — `incomeExpense_respectInclusiveDateRange`
   expected ৳600 for incomes 100+200+400; correct total is ৳700. Test fixed;
   production code was correct. (53 tests: 1 failure → 0.)
2. **Gradle daemon / worker TCP failure in sandbox** — Java localhost TCP
   failed due to IPv6; fixed locally with `-Djava.net.preferIPv4Stack=true`
   (tooling only, not committed). Dependencies were pre-fetched with curl
   into a local Maven repo because Java cannot use the sandbox egress proxy;
   the committed project uses standard google()/mavenCentral().
3. **Deprecated icons** — `Icons.Filled.ReceiptLong` / `MenuBook` replaced
   with AutoMirrored versions.
4. Code search: no TODO/FIXME/dummy data/hardcoded dashboard totals;
   no `allowMainThreadQueries`; English UI strings only proper nouns,
   developer credit, and technical labels.

### Round 2 — lint / build / layout audit
Findings and fixes:
1. **Lint error `ByteOrderMark`** in `Backup.kt` (literal BOM char) →
   replaced with `"\uFEFF"` escape. CSV export still writes a UTF-8 BOM.
2. **Lint warning `DataExtractionRules`** → added
   `res/xml/data_extraction_rules.xml` excluding all domains from cloud
   backup and device transfer (financial data stays on-device), wired via
   `android:dataExtractionRules`.
3. **Lint warning `MonochromeLauncherIcon`** → added `<monochrome>` to both
   adaptive icons.
4. Remaining lint warnings (accepted, documented): Modifier parameter order
   in one composable, obsolete SDK-int check in `ReminderWorker`,
   `mipmap-anydpi-v26` folder naming. None affect behaviour.
5. Layout QA was **code-level only** (constraints, weights, maxLines/ellipsis,
   insets via `navigationBarsPadding`, scroll containers, 48dp targets,
   tablet max-width 720dp). No emulator/device screenshot verification was
   possible: `/dev/kvm` does not exist in this environment.

## Acceptance criteria (spec section 26)

| # | Criterion | Status | Evidence |
|---|-----------|--------|----------|
| 1 | Builds successfully | Pass | `assembleDebug` + `assembleRelease` BUILD SUCCESSFUL |
| 2 | Launches successfully | Partial | No device/emulator available; compile + lint + manifest verified only |
| 3 | Entire UI in natural Bangla | Pass | Code audit; English only proper nouns/credit |
| 4 | Hind Siliguri applied | Pass | 4 TTFs in `res/font`, present in both APKs (release names obfuscated, sizes match) |
| 5 | Light + dark modes | Pass (code) | Material3 schemes, system + manual setting; not visually verified on device |
| 6 | Works offline | Pass | No INTERNET permission in APK (aapt2); Room/DataStore local only |
| 7 | Shop ledgers | Pass | `Khata.kt` shop list/detail, derived due |
| 8 | Daily purchase records | Pass | Multi-item `PurchaseFormScreen`, items table |
| 9 | Partial payments | Pass | Separate SHOP_PAYMENT entry; excess = negative due shown as জমা; unit-tested |
| 10 | Borrowed and lent money | Pass | Separate LENT/BORROWED balances per person; unit-tested |
| 11 | Receivables and payables | Pass | RECEIVABLE/PAYABLE create+settle, separate from loans |
| 12 | Daily income and expenses | Pass | Default + custom categories, payment-method labels |
| 13 | Financial calculations accurate | Pass | Long poisha only; 53 unit tests green |
| 14 | Transaction history | Pass | Search/filter/sort, edit/delete with recalculation |
| 15 | Reminders within platform constraints | Partial | WorkManager + notification channel + permission request; delivery inexact, not device-verified |
| 16 | Reports from real data | Pass | Daily/weekly/monthly/yearly, Canvas charts + text equivalents |
| 17 | Search and filtering | Pass | Global tx search, khata search, type/sort filters |
| 18 | Backup and restore | Partial | JSON versioned + UUID dedupe, CSV (UTF-8 BOM), PDF with Bangla font; not device-verified via SAF |
| 19 | Data persists after restart | Partial | Room + DataStore; not device-verified |
| 20 | Responsive layout | Partial | Max-width, LazyColumn, insets; code-level QA only |
| 21 | Critical financial tests pass | Pass | `testDebugUnitTest`: 53 tests, 0 failures |
| 22 | Source documented | Pass | README.md, KDoc/comments, PROGRESS.md, this AUDIT.md |
| 23 | Open-source licensing included | Pass | MIT LICENSE, README, CONTRIBUTING, SECURITY, CODE_OF_CONDUCT, CHANGELOG, font OFL |
| 24 | Real installable APK generated | Pass | Debug + signed release APKs, apksigner v2 verifies |
| 25 | Final deliverables documented | Pass | README.md + this file + final report |

## Later additions

| Addition | Status | Evidence |
|----------|--------|----------|
| About screen (Shohan Khan, helloiamshohan@gmail.com, mailto intent, dynamic version, MIT info, contact button) | Pass | `More.kt` AboutScreen; strings verified inside release APK dex |
| GitHub repo helloiamshohan-ops/hisabkhata | Partial | Repo creation blocked for the GitHub App (403); user to create manually. No GitHub writes attempted by this agent |
| GitHub Actions workflow | Pass | `.github/workflows/android.yml` (tests + debug APK; signed release only via secrets) |
| Reference-style redesign | Pass (code) | Pastel gradient, 24dp cards, hero card, circular quick actions, weekly chart, donut center total, floating pill nav with center + |
| UI golden rules | Partial | Tokens in `Dimens`, 48dp targets, ellipsis/maxLines; code-level QA only |

## Known limitations / residual risks

- **No on-device verification**: no emulator (`/dev/kvm` absent), no physical
  device. Launch, SAF export/import, notifications, PIN lock, and visual
  layout are compile/lint/code-verified only.
- **Binary assets in text-only snapshots**: Hind Siliguri TTFs and
  gradle-wrapper.jar are binary; the GitHub Actions workflow and README
  fetch them from their official sources when missing, so the repository
  builds either way. Repo: https://github.com/helloiamshohan-ops/hisabkhata
- **Release signing key** used here is a development key generated outside
  the repo. The owner must generate and protect their own key for publishing;
  updates signed with a different key will not install over this build.
- **Permissions in APK**: besides POST_NOTIFICATIONS, WorkManager's manifest
  merger adds WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, and
  FOREGROUND_SERVICE. There is **no INTERNET permission**.
- **Deviations from preferred stack** (documented, safer alternatives):
  manual DI instead of Hilt; explicit navigation state instead of Navigation
  Compose; custom Canvas charts instead of a chart library; org.json instead
  of Kotlin Serialization; no Coil (initials avatars, no remote images);
  single app module with package separation.
- PIN lock is a local convenience lock (salted SHA-256 in DataStore); the
  database is not encrypted. No biometric unlock.
- Reminder delivery is inexact (WorkManager); no exact-alarm promise.
- APK size is ~12–18 MB, largely `material-icons-extended`.

## Score (honest, evidence-based)

- Financial correctness: 9/10 (unit-tested; no device/instrumented run)
- Build & delivery: 9/10 (clean build, signed APKs, verified signatures)
- UI/design: 7/10 (implemented per reference; not visually verified)
- Documentation/open-source readiness: 8/10 (docs complete; no screenshots yet)
- Overall: **not 100/100** — a working, tested, signed build with clearly
  listed residual risks.

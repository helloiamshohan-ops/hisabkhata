# Contributing to হিসাবখাতা (HisabKhata)

Thank you for helping improve HisabKhata.

## Ground rules

- **Bangla first.** All user-facing text must be natural, conversational Bangla. No awkward literal translations.
- **Financial correctness first.** Money is integer poisha (`Long`), never floating point. Balances are derived from ledger entries, never stored totals. Never double-count: shop payments are not expense, loan recovery/borrowing is not income.
- **Privacy first.** No analytics, ads, accounts, or network calls. Do not add an `INTERNET` permission.
- **No fake UI.** Every button must work; no placeholder screens or dummy data in production code.

## Development setup

JDK 17 and Android SDK 35. If the font TTFs or Gradle wrapper jar are missing from your checkout, fetch them as described in `README.md` (Build section).

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

## Pull requests

1. Keep changes focused; explain the user-visible effect in Bangla or English.
2. Add or update unit tests for any financial logic change (`app/src/test/`).
3. Run unit tests and, if feasible, `./gradlew lintDebug` before submitting.
4. Follow the existing design system: 8dp spacing, 24dp cards, 48dp touch targets, Hind Siliguri, semantic colors with text/icon (never color alone).
5. Never commit keystores, passwords, API keys, or personal financial data.

## Reporting bugs

Include Android version, device, steps to reproduce, expected vs actual result, and — for calculation bugs — the exact entries and amounts involved. Do not attach real personal financial records; use sample data.

# Security Policy

হিসাবখাতা (HisabKhata) stores sensitive personal financial records on-device. Security reports are taken seriously.

## Design posture

- Offline-first; no `INTERNET` permission, no accounts, no analytics or advertising SDKs.
- Financial data is excluded from cloud backup and device transfer.
- Export/backup files are written only to locations the user picks via the Storage Access Framework.
- Optional PIN app lock uses a salted hash. It is an app-level lock and does **not** encrypt the database; device lock screen and storage encryption remain important.
- Release signing keys are never committed to this repository.

## Reporting a vulnerability

Email helloiamshohan@gmail.com with a description, affected version, and steps to reproduce using sample data only — never send real financial records. Please allow reasonable time for a fix before public disclosure.

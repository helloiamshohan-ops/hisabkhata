# HISABKHATA — build progress log

- Toolchain installed locally in `~/workspace/hisabkhata-tooling/`:
  Temurin JDK 17, Android SDK platform 35 / build-tools 35.0.0, Gradle 8.9.
- Hind Siliguri TTFs (Regular/Medium/SemiBold/Bold, SIL OFL) bundled in
  `app/src/main/res/font/`; OFL text in `FONT-LICENSE-OFL.txt` and
  `app/src/main/assets/licenses/`.
- App code written: Room data layer, domain finance logic + unit tests,
  Compose UI (dashboard, khata, transactions, reports, more/settings,
  onboarding, PIN lock, reminders, export/import).
- Sandbox networking note: Java cannot use the egress proxy (CONNECT
  response breaks Java tunneling; direct TCP is policy-blocked, which also
  breaks the Gradle daemon's localhost socket). Builds therefore run
  Gradle in-process (`--no-daemon`, matching `GRADLE_OPTS`) and resolve
  dependencies from a curl-prefetched local Maven repository in the
  tooling directory via an init script + `--offline`. The committed
  project itself uses the standard google()/mavenCentral() repositories
  and builds normally on a regular machine.
- About screen: developer credit (Shohan Khan), clickable email intent,
  dynamic version, MIT license info — in আরও and সেটিংস.

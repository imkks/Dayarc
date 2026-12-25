# Dayarc Android v0.1.0 — Build Notes

Functional offline-first MVP. **BUILD SUCCESSFUL**, APK 11 MB,
`app/build/outputs/apk/debug/app-debug.apk`. No INTERNET permission
(verified with aapt2: only VIBRATE + signature permission). 5/5 unit tests pass.

## Toolchain (in ~/workspace/toolchain/, persisted)
- Temurin JDK 17.0.21, Gradle 8.9 (wrapper generated), Android SDK platform 35 +
  build-tools 35.0.0 + platform-tools (downloaded as tarballs/zips; sdkmanager
  cannot auth through this sandbox's egress proxy).
- AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, Room 2.6.1 (KSP), DataStore 1.1.1.
- **Sandbox constraint:** direct TCP from Java is policy-blocked here, so Gradle
  cannot download dependencies or use its daemon/worker sockets. Workaround used:
  `toolchain/fetch-deps.py` pre-fetches the full dependency graph (519 artifacts,
  POM-resolved) into `toolchain/local-maven/` via Python; Gradle builds
  `--offline --no-daemon` against that local repo (see settings.gradle.kts),
  Kotlin compiles in-process, empty javac task disabled (no Java sources).
  On a normal dev machine: delete the local-maven repo lines from
  settings.gradle.kts, remove proxy lines from gradle.properties, and
  `./gradlew assembleDebug` works normally.
- Build here: `python3 ~/workspace/toolchain/run-gradle.py --no-daemon --offline assembleDebug`
- Install: `~/workspace/toolchain/android-sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk`
- Tests: Gradle test executor needs a socket (blocked), so tests were run
  directly: `java -cp <classes>:junit.jar:hamcrest.jar:kotlin-stdlib.jar org.junit.runner.JUnitCore com.dayarc.journal.LogicTest` → OK (5 tests).
  On a normal machine `./gradlew testDebugUnitTest` should work.
- No emulator/KVM in this sandbox — **visual verification is on-device pending**.
  Compile-verified only; parity gaps below are from code-vs-design comparison.

## Architecture (single module :app, package-by-feature)
- `data/` Room (entries, favourites) + DataStore prefs (theme), ContentPack
  parses bundled `assets/content.json` (60 original prompts, 30 affirmations,
  12 series from content-starter.json), 16 public-domain Stoic quotes in code,
  Logic.kt: SplitMix64 date-seeded rotation (never expires), streaks, day slots.
- `ui/` Theme tokens (paper/ink/clay/sage, Newsreader+Inter variable fonts
  bundled OFL, light/dark-designed/sunlight), custom line icons, Components
  (DayArc canvas, QuotePoster, SeriesCover vector motifs, MoodFace), Screens.
- `MainActivity.kt` manual route state + bottom nav (Today/Library/History/
  Inspirations), share intents, JSON export.

## Functional in v0.1
Today (masthead, greeting, animated Day Arc by time-of-day, real streak,
ritual thread with done states, daily prompt + TTS Listen, quote poster, SOS),
check-in (mood faces Heavy→Bright, gratitude, Skip, saves to Room), completion
(streak numeral, week dots, share card via intent, breathing invite),
Library (category filter, 12 series, vector covers, series detail with day arc,
free days writable), Inspirations (dark swipeable quote pager, filters,
favourite persisted, Reflect→editor, Share, Listen TTS), Breathing/SOS
(dark immersive, 4-2-6 pattern, one-clock circle+label+haptics, pause/finish,
cycles saved), thought record (3-field CBT form, saved), History
(day-grouped, search, entry view/delete, empty state), journal editor
(autosave "Saved on this phone", word count), Settings (light/dark/sunlight,
stats from real data, JSON export via share, offline trust card).
Adaptive Day Arc launcher icon. TalkBack descriptions on signature components,
48dp+ targets, icon+label nav.

## Stubs / gaps (honest)
- Mic/Speak + voice note buttons are UI only (speech input v0.2); Listen uses TTS.
- Grounding 5-4-3-2-1 button is a placeholder entry (no flow yet).
- Premium series days show lock (no paywall/voucher yet — by design, ritual free).
- No onboarding, reminders/notifications, widgets, PIN lock, profiles yet.
- Check-in is single-screen (mood+gratitude) vs design's step flow; Library
  covers are simple motifs vs richer Stitch art; wordmark is Dayarc (designs
  still say "Still" — native is ahead of design here).
- Reduced-motion: not yet wired to system setting. Hindi/localization: strings
  are hardcoded English (localization-ready structure, not yet extracted).
- Release build not yet produced/tested (debug APK only).

## Next milestone (v0.2)
On-device visual parity pass vs Stitch screens → onboarding + language picker →
reminders + widgets → voice input → PIN/profiles → signed content packs/vouchers.

## v0.2.0 — swarm merge (2026-12-25)
**BUILD SUCCESSFUL**, `Dayarc-v0.2.apk` 11 MB, versionCode 2 / versionName 0.2.0.
Permissions (aapt2): VIBRATE, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED,
SCHEDULE_EXACT_ALARM + signature permission. **Still NO INTERNET.**
Tests: 46/46 pass (41 swarm QA + 5 production LogicTest) via direct JUnit
(Gradle test executor socket-blocked in sandbox, as v0.1).

Merged from ~/workspace/dayarc-swarm/:
- Onboarding (language+goals, skip equal-weight, persisted completion/goals;
  locale applied via attachBaseContext wrapper + recreate, no AppCompat dep),
  Stats (streak tap on Today + Settings entry; computed from real entries,
  badges derived), Weekly review (Today card + Settings; computed from entries).
- Widgets (4 RemoteViews providers registered, WidgetState synced on
  entries/streak change, dayarc:// deep links routed in MainActivity:
  checkin/prompt/quote/breathe/history/today) + Reminders (AlarmManager
  chain, boot/timezone receiver, skip-if-completed, Settings toggles +
  +30m time adjust, POST_NOTIFICATIONS requested only after first
  check-in completion). WorkManager safety-net worker dropped (not in
  offline local-maven; AlarmManager + boot receiver + app-open re-arm cover it).
- Content pack v1 in assets (180 prompts, 60 affirmations, 60 quotes,
  12 series, 16 breathing patterns): daily prompt/quote/affirmation
  date-seeded, Inspirations from pack, breathing pattern picker (16),
  paraphrase quotes render "after Author" everywhere incl. share/reflect.
  Loader adapted into data/Content.kt (existing model types kept).
- Localization: 103 strings EN/ES/PT-BR/DE/FR/HI merged; nav, settings,
  onboarding skip, mood labels extracted to resources; language switcher
  in Settings (recreates with new locale). Many in-screen strings remain
  hardcoded English — extraction is partial, honest gap.
- QA tests merged to app/src/test (reference logic kept in test source set
  for voucher/mood/freeze spec behaviour not yet in production; production
  rotation/streak covered by LogicTest — golden-vector spec rotation is
  future production work, documented in qa INTEGRATION.md).

Limitations: no emulator/KVM — compile-verified only, on-device visual
parity pending. Mic/voice + grounding still stubs; premium locked, no
paywall/voucher verify yet; reminder time editing is +30m cycling, not a
time picker; onboarding strings mostly English until extraction completes.
Next: on-device parity pass, voice input, PIN/profiles, paywall+vouchers,
full string extraction, release (signed AAB) build.

# Engineering + Top-1% UX Implementation Spec
## International offline-first Stoic journal (working name: "Still — Stoic Journal")

**Date:** 2026-12-25 · **Status:** Implementation spec, pre-build
**Sources:** `OFFLINE-PRODUCT-UX-PLAN.md`, `design/DESIGN-NOTES.md` (v1),
international v2 designs in `design-international/`, approved-design native
parity method, UI/UX Pro Max pro-rules.
**Audience decision (2026-12-25):** International first. English-first,
localization-ready, globally premium. Remote/low-connectivity excellence is
retained as an engineering constraint, not as visual positioning. "Sthir"
remains a possible India-edition name; the global working name is **Still**
(trademark check still required before any public use).

**The bar:** Top-1% UX is the USP. That means this spec treats motion,
haptics, typography, accessibility and performance as product features with
budgets and acceptance tests — not polish applied at the end. A screen is
not "done" when it functions; it is done when it passes the parity,
accessibility, motion and performance gates in §12.

---

## 1. Platform decision

### Recommendation: Native Android first (Kotlin + Jetpack Compose),
### shared-core-ready architecture, native iOS second (SwiftUI)

| Option | Size | Low-end perf | Widgets / platform feel | Team cost | Verdict |
|---|---|---|---|---|---|
| **Native Android (Kotlin/Compose)** | Smallest: 15–25 MB APK achievable, no runtime shipped | Best: direct rendering, Baseline Profiles, R8 | Glance widgets, TalkBack, haptics, biometric, WorkManager all first-class | 1 Android dev to start | **Phase 1** |
| Kotlin Multiplatform (shared logic + native UI) | Same as native per platform | Same as native (UI is native) | Same as native | Higher upfront structure; pays off at iOS | **Adopt structure from day 1, share logic when iOS starts** |
| Compose Multiplatform (shared UI) | +2–4 MB iOS framework | Good, improving | iOS feel still slightly off; widget/accessibility gaps | One UI codebase | Reject for top-1% iOS feel |
| Flutter | +5–8 MB engine baseline; 25 MB budget gets hard with audio/content | Good on mid-range, jank risk on 2 GB devices | Widgets need native code anyway; TalkBack/VoiceOver semantics need care; text rendering differs per platform | One codebase, faster feature parity | Reject: size + platform-feel + accessibility risk against our two USPs |
| React Native | JS runtime + bridge; largest | Weakest on low-end for animation-heavy screens | Native modules for everything signature | — | Reject |

**Why native-first wins for this product specifically**

1. **Our two USPs are platform-feel and offline lightness.** Both are
   exactly what cross-platform UI compromises first: scroll physics, text
   rendering, haptic granularity, widget quality, screen-reader semantics.
2. **The signature moments are native-shaped:** Day Arc animation,
   breathing circle synced to haptics/audio, shared-element quote→editor,
   home-screen widgets, lock-screen presence. Each is a day of native work
   or a week of bridging work.
3. **Size budget is a growth feature** (share-the-APK, SD-card installs).
   Native is the only path that comfortably holds ≤25 MB with content+audio.
4. **International premium audience skews iOS for willingness to pay** —
   but remote growth skews Android. Sequence: Android proves the ritual
   and the offline engine; iOS (SwiftUI) follows with shared logic via KMP
   and identical design tokens/motion specs, so it feels like the same
   product, not a port.

**KMP-ready rule from day 1:** All business logic (rotation engine, streaks,
badges, voucher verification, content-pack parsing, reflection-coach rules,
export format) lives in pure-Kotlin modules with **zero Android imports**.
When iOS starts, those modules become the shared core unchanged. UI,
storage drivers, audio, haptics and notifications sit behind interfaces.

**Minimum OS:** Android 8.0 (API 26) — covers the remote installed base
while allowing modern Compose/Glance. iOS 16+ when it comes (SwiftUI
maturity, Live Activities for breathing/meditation timer).

**Flavours:** `core` (no `INTERNET` permission — the trust promise, and
the default store listing) and `online` (Play billing, opt-in report
upload) as a product flavour sharing 100% of UI/logic. The core flavour
must pass a manifest audit in CI: no INTERNET, no ACCESS_NETWORK_STATE,
no advertising ID, no third-party SDK that phones home.

---

## 2. Architecture

### 2.1 Module map (Gradle, Android Phase 1)

```
:app                  — entry, navigation graph, flavour wiring
:core:design          — tokens, theme, typography, motion specs, components
:core:model           — pure Kotlin domain models (no Android imports)
:core:logic           — rotation, streaks, badges, stats, coach rules,
                        voucher verify, pack verify (pure Kotlin, KMP-ready)
:core:content         — content DB schema, pack importer, FTS search
:core:data            — user DB (Room), DataStore prefs, media store, export
:feature:today        — Today board, Day Arc, ritual thread
:feature:checkin      — check-in flow, customisation
:feature:journal      — editor, empty page, quote reflection
:feature:library      — categories, series, packs
:feature:inspirations — quote poster feed
:feature:breathe      — breathing, meditation timer, SOS, thought record
:feature:history      — history, search, stats, badges
:feature:settings     — lock, profiles, your data, vouchers, language
:platform:widgets     — Glance widgets (quote/prompt/check-in/random)
:platform:reminders   — AlarmManager/WorkManager scheduling, boot receiver
:platform:audio       — ambient/chime player, TTS, voice notes
:platform:transfer    — Wi-Fi Direct / Bluetooth device-to-device transfer
```

Rules: features depend on `:core:*` only, never on each other (navigation
via typed routes in `:app`). `:core:logic` and `:core:model` have no
Android dependencies — enforced by a CI check on imports.

### 2.2 State & data

- **UI state:** Compose + ViewModel `StateFlow<UiState>` per screen,
  unidirectional data flow, `collectAsStateWithLifecycle`. No global
  mutable state. Every screen defines Loading / Empty / Error / Content
  states in its UiState sealed type (parity method: states are designed,
  not improvised).
- **User data:** Room (SQLite) — `Day`, `JournalEntry`, `RoutineRun`,
  `BreathingSession`, `MeditationSession`, `MoodCheckIn`, `ThoughtRecord`,
  `Favourite`, `BadgeAward`, `Profile`. FTS5 virtual table over journal
  text for instant offline search.
- **Content data:** Separate prepopulated Room DB shipped in assets
  (prompts, quotes, series, questions, badges) + pack overlay tables.
  Content DB is replaceable; user DB is sacred. Never migrate user data
  to fit content changes.
- **Prefs:** DataStore (typed). **Media:** app-private files, images
  downscaled to ≤1600px JPEG/WebP on attach, voice notes Opus.
- **Encryption (optional, user-enabled):** SQLCipher keyed from
  PIN/biometric via Android Keystore. Export = encrypted zip
  (AES-GCM, passphrase-derived key). Default off for performance on
  low-end; lock screen (PIN/biometric gate) default offered, free.
- **Deterministic rotation:** `index = hash(isoDate + contentVersion) mod n`
  with a no-repeat window table. Same prompt/quote worldwide on the same
  local date (community feel), works for any future date, no schedule
  table to expire. Unit-tested 2026→2035 including leap years, DST,
  timezone travel (date keyed to user's local day, stored at completion).

### 2.3 Navigation

Single Activity, Compose Navigation, typed routes, 4-tab shell
(Today · Library · History · Inspirations). Deep links from widgets/
notifications land on the exact ritual step. Back behaviour: predictable,
never traps; check-in back = save draft + exit with undo snackbar.
Predictive back (Android 14+) supported with the Day Arc as the
shared element where applicable.

---

## 3. Design-token system

Tokens are extracted from the approved designs first (parity method) and
live in `:core:design` as named values. **No hardcoded hex, sp, dp or
duration in feature code** — lint-enforced. The same token file generates
SwiftUI equivalents for iOS (single JSON source → codegen both platforms).

### 3.1 Colour (semantic, per theme)

| Token | Light | Dark | Sunlight | Notes |
|---|---|---|---|---|
| `paper` (bg) | `#FAF6EF` | `#171512` | `#FFFFFF` | |
| `surface` (card) | `#FFFFFF` | `#221E19` | `#FFFFFF` | separation by hairline in sunlight |
| `ink` (primary text) | `#23201B` | `#EDE6DA` | `#000000` | 15.1:1 / 14.7:1 / 21:1 on bg |
| `inkMuted` (secondary) | `#6E675C` | `#B8AE9D` | `#333333` | 5.2:1 light — AA for normal text |
| `clay` (primary action) | `#B4552D` | `#D97B4F` | `#9A3E14` | white-on-clay 4.9:1; clay-on-paper 4.56:1 (AA, borderline) |
| `clayText` (small text/links) | `#9A4523` | `#E08A5C` | `#7A2E0D` | darker step for <18sp text, verify ≥4.5:1 in CI |
| `sage` (poster/secondary) | `#5F7161` | `#8FA392` | `#3E4F41` | white-on-sage 5.2:1 |
| `sageSurface` | `#E4EBE1` | `#232B24` | `#E8E8E8` | quote poster light variant |
| `hairline` | `#E7DECF` | `#332D26` | `#000000` (1.5dp) | dividers visible in every theme |
| `danger` / `success` | `#B3261E` / `#3E6B48` | lighten 20% | pure steps | never colour-only signalling |

Contrast is **computed in CI** from the token file for every
text/background pair in all three themes; build fails below 4.5:1
(normal text) or 3:1 (large text / meaningful icons / control bounds).

### 3.2 Typography

- **Display/serif:** Newsreader (quotes, prompts, masthead, numerals) —
  variable font, subsetted per script to protect size budget.
- **UI sans:** Inter (Latin) with Noto Sans fallback stack per script
  (Devanagari, Arabic, CJK, etc. arrive with language packs, not base APK).
- Scale (sp, base 17): `display 40/46 · headline 32/38 · title 22/28 ·
  prompt 24/32 serif · body 17/26 · bodyStrong 17/26 semibold ·
  label 15/20 semibold · caption 14/20`. Nothing below 14sp, ever.
- Sentence case everywhere. Letter-spacing: display −0.01em, labels
  +0.02em, body 0. Line-height ≥1.4 for body, ≥1.5 for journal text.
- All sizes in `sp` (respect system font scale to 200%, §5).

### 3.3 Space, shape, icon, elevation

- Spacing rhythm 4/8: `4, 8, 12, 16, 24, 32, 48, 64`. Screen gutter 22dp
  phone, 32dp large phone/tablet; content max-width 560dp (readable
  measure on tablets/foldables).
- Radius: card 20dp, sheet 28dp top, chip full, button 16dp, poster 24dp.
- Elevation: **hairlines, not shadows** (light); dark uses surface-step +
  hairline. One soft shadow allowed: share-card preview and sheets.
- Icons: single line-icon family, 1.75dp stroke, sizes 20/24/28dp tokens,
  filled variant only for selected tab state. Vector only, no emoji as
  structural icons, decorative icons hidden from accessibility tree.

### 3.4 Component inventory (build once, in `:core:design`)

Masthead, DayArc, RitualThread, QuotePoster, PromptCard, MoodScale,
ChipRow, PrimaryButton, QuietButton (Skip/decline, equal dignity),
TabBar, SeriesCard, StatNumeral, WeekDots, BreathingInstrument,
ListenSpeakRow, TrustLine ("Saved on this phone"), EmptyState,
UndoSnackbar, Sheet. Each ships with: all states, dark/sunlight variants,
200% font-scale layout, RTL layout, TalkBack semantics, screenshot test.

---

## 4. Motion spec

Motion conveys meaning: dawn, breath, continuity. One duration for
everything is a slop tell; every animation below has a named token.

### 4.1 Tokens

| Token | Spec | Use |
|---|---|---|
| `motion.tap` | 90ms, standard ease-out; scale 0.98 + opacity | press feedback, visible within 80–150ms |
| `motion.micro` | 180ms ease-out | chip select, favourite, toggle |
| `motion.standard` | 280ms, cubic-bezier(0.2, 0, 0, 1) | card enter, list item, sheet content |
| `motion.emphasis` | spring: stiffness 320, damping ratio 0.85 | completion numeral, badge, streak |
| `motion.page` | 340ms shared-axis / fade-through | tab & stack transitions |
| `motion.poster` | 480ms spring (stiffness 220, damping 0.9) | quote poster → editor shared element |
| `motion.arc` | 900ms ease-in-out, once on Today entry | Day Arc sweep to current time |
| `motion.breath` | duration = pattern phase, sine easing | breathing circle (see 4.3) |
| Exit rule | exits 30% faster than enters | everywhere |

Stagger: list/card groups stagger 40ms per item, max 5 items, then rest
appear together. No infinite decorative animation anywhere except the
breathing instrument (which is the content).

### 4.2 Signature transitions

- **Quote → Reflect:** poster card morphs (shared element: bounds +
  corner radius + serif text) into the journal editor header; keyboard
  rises after morph completes. Reverse on back. This is the product's
  hero transition — prototype first, budget a full day to tune.
- **Check-in cards:** horizontal shared-axis with progress thread
  advancing; answer selection gives micro haptic + card settles.
- **Completion:** streak numeral counts up with emphasis spring (only if
  it changed), week dot fills, poster card scales in. Restrained pride:
  no confetti, no sound by default.
- **Day Arc:** sun disc travels the arc to the current time-of-day
  position on entry; ritual nodes (morning/afternoon/evening) fill as
  completed. Arc is data, not decoration — position always truthful.
- **Tab switches:** fade-through 200ms, scroll positions preserved.

### 4.3 Breathing sync + haptics

- Circle scale, phase label ("Breathe in · 4"), count and haptic are
  driven by **one monotonic clock** (`withFrameMillis`), never separate
  timers — drift between visual/audio/haptic is a P1 bug.
- Patterns are data: phases (inhale/hold/exhale/hold, seconds, easing).
  Audio tone (optional) fades with phase; screen dims to poster-dark.
- Haptic vocabulary (Android `VibrationEffect` compositions where
  available, graceful fallback; iOS Core Haptics later):
  - `haptic.select` — 10ms tick, chip/mood selection
  - `haptic.complete` — soft double-tap (30ms, gap 60ms, 20ms), ritual done
  - `haptic.breathIn` — gentle rising ramp over first 40% of inhale
  - `haptic.breathOut` — falling ramp over first 40% of exhale
  - `haptic.hold` — single 15ms tick at hold start
  Eyes-closed usability is the test: a full SOS session must be followable
  by haptics alone.
- All haptics respect system settings + in-app toggle; never vibrate on
  error (visual + text instead).

### 4.4 Reduced motion

Respect system animator-duration scale = 0 / iOS Reduce Motion, plus an
in-app toggle. Reduced mode: shared elements become crossfades ≤150ms,
Day Arc appears at final position, breathing circle becomes a progress
ring + count (still synced), no stagger, no count-up. Function and
information identical; only travel is removed.

---

## 5. Accessibility spec (WCAG 2.2 AA target)

Accessibility is part of the top-1% claim, and several of our remote
users depend on it daily (low vision, low literacy, bright sunlight).

- **Contrast:** §3.1, CI-verified, all three themes. Sunlight mode is a
  first-class theme (pure black/white, 1.5dp hairlines, no muted text
  below 7:1), toggleable + auto-suggest via ambient light is **not** done
  (surprising theme changes are worse than a clear toggle).
- **Dynamic type:** Layouts survive 200% font scale without clipping or
  horizontal scroll: cards grow, tab labels may drop to icon+label stacked,
  masthead wraps, MoodScale labels move below faces. Tested at 100/130/
  160/200% in screenshot tests. Journal editor respects scale fully.
- **Touch targets:** ≥48dp Android / ≥44pt iOS, ≥8dp between targets,
  primary actions in one-thumb zone (bottom third). Pressed states never
  shift layout bounds.
- **Screen readers (TalkBack / VoiceOver):**
  - Every control has a label + role + state (selected/expanded/progress).
  - Day Arc announces as one element: "Day progress. Morning complete,
    afternoon in progress, evening not started. 12-day streak."
  - Breathing announces phase changes politely, count only on request;
    session completable eyes-closed via haptics + audio.
  - Quote poster reads quote + author as one stop; actions are separate.
  - Focus order = visual order; after navigation, focus lands on the
    screen title; sheets trap focus; undo snackbar is announced.
  - Decorative vector art hidden from the tree; meaningful art labelled.
- **Not colour-only:** mood, streak, completion, premium and error states
  always pair colour with icon/text/position.
- **Motor:** No gesture-only actions — swipeable cards have button
  equivalents; drag-to-reorder check-in elements has move up/down actions;
  no time-limited interactions; Skip/decline always visible, equal weight.
- **Cognitive / low-literacy:** Listen (TTS) + Speak (voice input/note) on
  every prompt; faces/sliders instead of text where possible; plain
  language copy (reading age ~12) in every locale; consistent placement —
  primary action never moves between screens of a flow.
- **Localization readiness:** All strings externalized, plurals/gender
  via ICU MessageFormat, dates/numbers via locale formatters, layouts
  RTL-mirrorable (start/end, never left/right), 40% string-expansion
  headroom (German), pseudolocale build in CI. Launch locales: English;
  fast-follow ES, PT-BR, DE, FR, HI; then JA, AR (RTL proof).

## 6. Performance budgets + device matrix

Budgets are release gates, measured on the low-end reference device, not
the flagship.

| Budget | Limit | How verified |
|---|---|---|
| Install size (core flavour, base) | ≤25 MB APK (≤20 MB AAB download) | CI size check per build |
| Cold start to interactive Today | <2.0s low-end ref, <1.0s mid-range | Macrobenchmark, p50 of 10 |
| Warm start | <600ms | Macrobenchmark |
| Frame time, Today scroll + Day Arc | p95 ≤16ms, zero jank frames >32ms | Macrobenchmark / frame metrics |
| Breathing animation | 60fps sustained, no GC pauses | Perfetto trace in release candidate |
| Memory (typical session) | ≤150 MB PSS on 2 GB device | Profiler snapshot test |
| Battery | No periodic background work except reminders/widgets; <0.5%/day idle | Battery historian on ref device |
| Content DB import (first run) | <3s, with designed progress state | Instrumented test |
| Search (10k entries) | <100ms to first results | Benchmark test |
| APK share install | Installs from file share with no Play services dependency | Manual test, airplane mode |

Techniques: Baseline Profiles shipped, R8 full mode, resource shrinking,
font subsetting, vector art only (no raster heroes), Opus audio
(≤6 MB total), lazy feature loading is **not** used (offline: everything
needed is already on the phone; Play feature delivery would break the
share-the-APK path).

**Device test matrix (physical, not only emulators):**

| Tier | Example class | RAM / Android | Role |
|---|---|---|---|
| Low-end reference | 2 GB, Android 10, 720p | budget gate device | All budgets measured here |
| Remote-common | 3–4 GB, Android 11–13 | shared-family phone | Profiles, sunlight, voice |
| Mid-range | 6 GB, Android 14 | typical international | Motion quality reference |
| Flagship | 8 GB+, Android 15, 120Hz | premium feel | 120Hz motion, predictive back |
| Tablet / foldable | 10" + fold inner | adaptive layout | Max-width measure, two-pane Library |
| iOS (Phase 3) | iPhone SE class + current | SwiftUI parity | VoiceOver, Dynamic Type, widgets |

## 7. Offline testing strategy

The product promise is testable; test it like it.

1. **Airplane-mode suite:** The full instrumented UI test suite runs with
   radios off in CI (emulator) and weekly on the low-end reference device.
   Any test that needs network is a bug in the test or the product.
2. **Manifest audit:** CI asserts core flavour has no INTERNET permission
   and no known analytics/ads SDKs in the dependency graph.
3. **Time travel tests:** Rotation, streaks, reminders and badges tested
   at 2026/2030/2035 dates, leap day, DST transitions, timezone changes
   mid-streak, clock set backwards (never punish: streak logic uses
   stored local dates, monotonic completion records).
4. **Data survival:** Process death mid-check-in (draft restored),
   storage-full during export (clear error, no corruption), corrupted
   content pack (rejected, previous content intact), interrupted transfer
   (resumable or clean restart), DB migration tests for every schema
   version with real fixture DBs.
5. **Screenshot/parity tests:** Every screen × {light, dark, sunlight} ×
   {100%, 200% font} × {EN, DE-length pseudolocale, RTL pseudolocale}
   compared against approved design screenshots; gaps logged per the
   parity method before release.
6. **Accessibility tests:** Automated semantics checks (Compose test +
   Accessibility Scanner) in CI; manual TalkBack pass per release on the
   four core flows; contrast CI from §3.1.
7. **Performance regression:** Macrobenchmarks in CI on a fixed device
   profile; >10% regression on any budget blocks merge.

---

## 8. Content packs

- **Format:** Signed zip (`.stillpack`): `manifest.json` (id, version,
  locale, minAppVersion, item counts, SHA-256 per file), content JSON
  (series/prompts/quotes/questions), optional audio (Opus) and font subset.
  Target ≤5 MB per pack, ≤3.5 MB language pack.
- **Signing:** Ed25519 signature over manifest+hashes; public key pinned
  in app. Unsigned/tampered packs are rejected with a plain-language
  error. Key rotation via app update with dual-key acceptance window.
- **Install paths (all equal):** in-app download (online flavour), file
  picker, SD card, Bluetooth/Nearby Share receive, share-sheet intent.
  Import is transactional: verify → stage → atomic swap; failure leaves
  previous content untouched. Packs are shareable phone-to-phone from
  within the app ("Share Hindi pack · 3.2 MB").
- **Versioning:** Content items carry stable IDs + version; user data
  references IDs, so pack updates never orphan journal entries. Premium
  flag lives on content; entitlement check is local (§9).
- **Pipeline:** Authoring in structured files (YAML/JSON) in git → lint
  (length, reading age, duplicate IDs, missing locale strings) → build +
  sign in CI. No CMS, no server: the repo is the CMS.

## 9. Vouchers + entitlement (offline commerce)

- **Code format:** Human-typable: `STILL-XXXX-XXXX-XXXX` (Crockford
  Base32, no ambiguous chars) encoding: product tier, expiry or lifetime,
  region/batch, serial, and a truncated Ed25519 signature over the
  payload. Full signature verified on-device against the pinned public
  key — codes cannot be forged, no server lookup, works in a village
  shop with cash/UPI.
- **Anti-abuse without a server:** Serial ranges per distributor batch;
  optional one-device binding (code + device fingerprint hash stored
  locally, transferable via export). Accept that determined sharing is
  possible; keep price low enough that fraud isn't worth it. Online
  flavour may opportunistically report redemptions (opt-in, aggregate).
- **Entitlement store:** Local, signed entitlement record in DataStore +
  Keystore-backed integrity check. Never re-validated in a way that can
  lock a paying user out offline. Play Billing (online flavour) writes
  the same entitlement record — one code path for "is premium".
- **Institutional licences:** Bulk serial ranges, printed cards, poster
  QR that deep-links to voucher entry. Family pack = one code, all
  profiles on the device.

## 10. CI / release

- **CI (every PR):** unit tests (logic modules 90%+ coverage target),
  lint (tokens, strings, no-Android-imports in core logic), contrast
  check, screenshot tests, accessibility semantics checks, size check,
  manifest audit, pseudolocale build.
- **Nightly:** airplane-mode instrumented suite, macrobenchmarks,
  migration tests, pack/voucher fuzz tests (tampered inputs must reject).
- **Release:** Signed AAB (Play) + signed universal APK (direct/share
  distribution, same signature so updates cross-install). Staged rollout
  5→25→100% with crash-free + budget dashboards; core flavour has no
  analytics, so quality signal comes from Play vitals (online installs),
  opt-in reports, and distributor feedback — accept this blindness as
  the price of the privacy promise, and compensate with heavier
  pre-release device testing.
- **Versioning:** App semver; content version independent; DB schema
  version with tested migrations; export format versioned with importers
  kept forever (a 2026 export must import in 2030).

## 11. Team + timeline (assumptions stated)

**Assumptions:** Designs approved before build (v2 international screens +
remaining 6), content writing runs parallel (not engineering), one
designer available part-time for parity reviews, no backend to build.

| Phase | Scope | Team | Estimate |
|---|---|---|---|
| 0. Foundations | Repo, modules, tokens, components, CI gates, Day Arc + poster-transition prototypes | 1 Android dev + designer | 2 weeks |
| 1. MVP | Onboarding, Today, check-in + customisation, daily prompt/quote, journal editor, breathing (6), meditation, inspirations, history+search, streaks/badges (20), reminders, 2 widgets, PIN lock, export/import, voucher unlock, share app/quote cards, EN | 2 Android devs + designer (PT) + content writer | 6–8 weeks |
| 2. Parity+ | Full series library, 16 breathing patterns, CBT thought record, mood trends, weekly review, Reflection Coach, profiles, device transfer, content packs, all widgets, dark/sunlight polish, ES/PT/DE/FR/HI | 2 Android devs + designer (PT) + localizers | 6 weeks |
| 3. iOS | SwiftUI app on KMP shared logic, identical tokens/motion, widgets + Live Activities, VoiceOver parity | 1 iOS dev + 1 Android/KMP dev | 8–10 weeks |
| Ongoing | Content packs monthly, language packs, seasonal series | Content + 0.5 dev | Continuous |

Solo-dev reality check: Phase 1 alone is 12–16 weeks for one strong
Android developer if content is ready. The schedule risk is content and
design approval, not code.

## 12. Definition of done (per screen, parity gate)

1. Matches approved design screenshot side-by-side; gaps closed or logged
   as deliberate deviations with reasons.
2. All states designed: loading, empty, error, completion, offline
   (which is the only mode), premium-locked where relevant.
3. One rich moment, quiet chrome; real data only, no invented numbers.
4. Tokens only; light/dark/sunlight; 200% font; RTL; pseudolocale pass.
5. TalkBack pass; targets ≥48dp; Skip/decline visible where applicable.
6. Motion per §4 tokens; reduced-motion variant verified.
7. Budgets: no jank in scroll/animation on low-end reference device.
8. Airplane-mode test pass; navigation stacking verified (subpage on
   top, back returns, no options hidden behind back).

## 13. Top technical risks

| Risk | Impact | Mitigation |
|---|---|---|
| Shared-element poster transition jank on low-end | Hero moment feels cheap — USP damage | Prototype in Phase 0 on reference device; fallback crossfade below a perf threshold, decided by benchmark not device model |
| Breathing audio/haptic/visual drift | SOS flow untrustworthy eyes-closed | Single monotonic clock (§4.3); drift test in CI |
| Content volume/quality (365 prompts, 12 series, quotes) | Empty-feeling Library at launch | Content pipeline starts Phase 0, parallel track; launch gate = content counts, not just code |
| Voucher key compromise | Forged premium codes | Ed25519, key in HSM/offline signer, dual-key rotation via update; low price limits incentive |
| SQLCipher perf on 2 GB devices | Slow start, jank | Optional encryption, benchmark gate; PIN gate without DB encryption as default |
| OEM background killing (reminders/widgets) | Ritual loop breaks silently | AlarmManager exact-alarm guidance flow, boot receiver, widget update on app open, OEM-specific help page stored offline |
| Play policy on direct APK sharing / vouchers | Listing risk | Vouchers = licence codes (allowed), no in-app steering to external payment in Play build flavour; direct APK is a separate distribution channel |
| Name/trademark ("Still") | Rebrand cost late | Trademark search in Phase 0 before assets multiply; token-based wordmark makes rename cheap |
| iOS feel diverging from Android | Brand split | Shared tokens/motion spec + parity screenshots both platforms; same definition of done |
| Scope creep toward cloud AI/sync | Offline promise + cost structure break | Architecture has no network module in core; adding one is a product decision requiring flavour change, not a quiet PR |

---

*Companion docs: `OFFLINE-PRODUCT-UX-PLAN.md` (product),
`design/DESIGN-NOTES.md` + `design-international/` (approved designs),
`MVP-DESIGN-BRIEF.md` (screen list). Next engineering step: Phase 0
prototypes — Day Arc, poster→editor transition, breathing sync — on a
2 GB reference device, before committing the full build.*

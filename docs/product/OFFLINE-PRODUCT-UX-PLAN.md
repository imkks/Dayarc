# Offline-First Stoic Journal — Product & UX Plan

**Goal:** Offer the same core experience as the researched stoic. app (2026.9),
but designed to work *forever without internet*, so we can grow in remote /
low-connectivity areas.

**Source:** Research package `stoic-2026.9-everything-for-ipadwala.zip`
(shared by Muscular Coder via Pikachu, 2026-12-25). Feature facts below come
from its `01-features.md`, `06-content-data.md` and
`FRESH-VERSION-ASSESSMENT-STOIC.md`.

**Clean-room rule:** We copy the *feature set and product logic*, not the
publisher's code, prompts, artwork, audio or copy. All content is written /
licensed fresh. Stoic quotes from public-domain translations are fine with care.

---

## 1. The big insight

The researched app is already local-first:

- Bundled on-device: 2,439 journal templates, 1,898 daily prompts, 281 series,
  3,705 questions, 2,391 quotes/affirmations, 69 badges, daily-quote schedule,
  ambient/bell audio, artwork, fonts, prepopulated Room DBs.
- No account, no journal sync, no content CDN. Content updates ship with app updates.
- Only **6 own-backend endpoints**, all optional: AI inline-action,
  AI user-memories, vector analysis, vector search, gift-code redemption,
  newsletter signup. Plus store entitlement (RevenueCat/Play).

**Verdict: ~95% feature parity is possible fully offline.** The only real
loss is cloud AI — and that can be replaced with on-device reflection tools
(Section 6). Everything else is a design + engineering discipline problem,
not a connectivity problem.

---

## 2. Who this is for (remote-first personas)

1. **Low-connectivity Android user** — 2G/3G or data only in town, prepaid data
   is expensive, phone is low-end (2–4 GB RAM, 32 GB storage, shared with family).
2. **First-time journaling user** — may prefer Hindi / regional language,
   may be more comfortable speaking than typing, large text helps.
3. **Privacy-sensitive user** — shared device; journal must lock per profile.
4. **Community distributor** — teacher, NGO worker, health worker, coach who
   installs the app for others via Bluetooth / SD card / QR poster, no Play Store.

Design for persona 1–3; distribute through persona 4.

## 3. Product principles (non-negotiable)

1. **Airplane-mode forever.** Every core flow works with zero network, zero
   account, zero expiry date. Test every release in airplane mode.
2. **No INTERNET permission in the core build.** This is a trust feature we can
   print on the poster: "Your journal never leaves your phone." (Optional
   online add-ons live in a separate flavour/module, clearly labelled.)
3. **Small and light.** Install ≤ 25 MB, works on 2 GB RAM, cold start < 2 s,
   battery-friendly (no background polling, no analytics SDKs phoning home).
4. **Never block the ritual.** No paywall, signup, update prompt or sync error
   may interrupt Today's check-in. Monetisation sits beside the ritual, never in it.
5. **Content never expires.** The researched app's bundled schedules end
   2026-10-11 (prompts) and 2026-12-31 (quotes). We use a deterministic
   date-seeded rotation over a renewable content library — it works in 2035
   on a phone that never updates.
6. **Speakable, tappable, readable.** Voice input, audio prompts (TTS),
   icon + label everywhere, ≥48dp targets, sunlight-readable contrast,
   font scaling to 200%, dyslexia-friendly font option.
7. **Shareable without a server.** Quote cards as images, app + content packs
   shareable phone-to-phone, printed QR / voucher codes.

---

## 4. Feature parity map

### A. Keep 1:1, fully offline (the core product)

| Feature (from research) | Offline plan |
|---|---|
| Onboarding questionnaire (reason, struggles, goals, reminders) | Keep, shorten to <60 s, no newsletter step, no paywall before first check-in |
| Today board (swipeable cards, date jump, streak) | Keep — this is the home screen and the habit loop |
| Daily Check-In (morning/afternoon/evening routines) | Keep, fully customisable: reorder, add prompts, custom prompt, custom metric (scale/binary) |
| Daily prompt journal + guided journals | Keep, with our own original template library |
| Library: categories, collections/series, featured | Keep |
| Free journaling "empty page", rich text (bold/italic/headings), photo attach | Keep; store media compressed on-device |
| Journal on a quote ("Reflect on it") | Keep |
| Breathing exercises (16 types, pace/cycles, animation) | Keep all patterns; haptic + audio pacing for eyes-closed use |
| Meditation timer (duration, background sounds, chimes) | Keep; bundle compressed audio (opus), per-sound volume |
| Quotes & affirmations feed, filters, favourites, themes | Keep; add "share as image card" (growth loop) |
| History (day-grouped, filters, edit/delete) | Keep; add full-text search (SQLite FTS5, on-device) |
| Stats, streaks, badges (69) | Keep; streak freeze earned offline, no server validation |
| Thoughts (CBT record: thought → challenge → alternative, distortions, mood) | Keep and promote — it's high-value and 100% offline |
| Mood check-in + metrics | Keep; simple trend charts rendered locally |
| Local reminders (morning/evening/theme/prompt) + boot reschedule | Keep |
| Home-screen widgets (daily quote, prompt, check-in, random quote) | Keep (Glance) — huge retention lever with zero network |
| PIN + biometric lock | Keep, free (not premium) — shared-device trust |
| Export / import (JSON/zip) | Keep + encrypted export, device-to-device transfer (Section 7) |
| Themes, accent colours, light/dark | Keep; add high-contrast "sunlight" mode |

### B. Adapt: same user value, offline mechanism

| Online feature | Offline replacement |
|---|---|
| AI mentor replies (Marcus, Seneca, …) | **Reflection Coach**: rule-based, on-device. Picks a relevant public-domain quote + 2–3 Socratic follow-up questions matched to the entry's themes (keyword/theme tagging, no cloud). Feels personal, costs nothing, works on 2 GB RAM. Optional later: small on-device model as a downloadable pack for capable phones. |
| AI journal analysis / follow-up questions | Template-driven follow-ups + weekly review auto-generated from local stats ("You wrote 5 days, mood rose after breathing days…") |
| AI Memories (extracted facts about user) | **"About me" card** the user writes/edits themselves + locally suggested facts ("You often mention: family, work") they can accept/delete. User owns it, nothing leaves the phone. |
| Vector search over past entries | FTS5 full-text search + tag/theme browsing + "on this day" resurfacing |
| Gift-code redemption (server) | **Signed voucher codes**: Ed25519-signed codes verified on-device. Works for cash/UPI sales in a village shop, NGO/school licences, printed cards. No server, no fraud (signature can't be forged). |
| Premium entitlement (RevenueCat/Play) | Play billing when online *or* signed voucher; entitlement cached locally forever, never re-validated in a way that can lock a paying user out offline. |
| Newsletter signup | Drop. Replace with in-app "What's new" in content packs + WhatsApp channel link shown only when online. |
| Content updates via app update | **Content packs**: small signed packs (new series, language, audio) installable via app update, SD card, Bluetooth share, or download when in town. Versioned, delta-sized (target < 5 MB). |
| Analytics / crash reporting (Sentry/Amplitude) | Local-only counters; opt-in, user-visible "send report" when online. No silent egress — keeps the no-internet promise honest. |

### C. Drop / defer

- Cloud sync / accounts — defer; if added later it is *opportunistic*
  (syncs when network appears, never blocks, local copy is source of truth).
- Social feed, comments, leaderboards — anti-pattern for this audience.
- Remote push — local reminders already cover it.

---

## 5. UX design

### Information architecture (keep the proven 4 tabs)

**Today · Library · History · Inspirations** — same mental model as the
researched app, labels localised with icons. Settings lives behind a gear on
Today (stats, badges, lock, your data, language, vouchers).

### Key flows

1. **First open (<60 s to value):** Language picker (with audio sample) →
   3 questions max (what brings you / struggle / goal) → reminder time →
   straight into first check-in. No account, no paywall, no permissions
   upfront (ask notification permission *after* first completion, with a reason).
2. **Daily ritual (the loop):** Widget/notification → Today board → check-in
   cards (mood → gratitude → focus → one prompt) → completion + streak +
   quote card → optional breathing/meditation. Target: 3 minutes, one thumb.
3. **Low-literacy path:** Every prompt has a speaker button (TTS) and a mic
   button (on-device speech-to-text where available; else voice-note entry
   stored as audio journal). Mood/scale questions are faces/sliders, not text.
4. **Shared phone:** Optional profiles, each with its own PIN/biometric and
   its own journal. Profile switcher on lock screen. This alone unlocks
   family adoption in remote households.
5. **Bad day / SOS:** One-tap calm: breathing (SOS pattern) + grounding
   exercise + CBT thought record, reachable from Today and widget. No
   medical claims; gentle signposting to local help resources stored offline.
6. **Weekly review (Sunday card):** Auto-generated from local data — days
   journaled, mood trend, top themes, one quote, one suggested series.
   Replaces cloud AI analysis with something honest and free.

### Visual direction

Calm, warm, paper-like; large serif for quotes, highly legible sans for UI.
Works in bright sunlight (high contrast) and at night (true dark). Artwork is
lightweight vector/gradient, not heavy images — keeps the APK small and
renders fast on low-end GPUs. (Use our ui_ux_pro_max + unslop skills and
Stitch for screen design; approved_design_native_parity for build fidelity.)

### Languages (phased)

Phase 1: English + Hindi. Phase 2: Marathi, Bengali, Tamil, Telugu, Kannada,
Malayalam, Gujarati, Punjabi — each as a downloadable/shareable language pack
(UI strings + prompts + quotes), so base install stays small.

---

## 6. Content plan (original, renewable, never expiring)

- **Daily prompts:** 365+ original prompts across themes (gratitude, courage,
  patience, family, work, nature…). Deterministic rotation:
  `prompt = library[hash(date + theme_cycle) mod n]` with no-repeat window —
  same prompt for everyone on the same day (community feel, poster-friendly),
  works for any future date.
- **Quotes:** Public-domain Stoic texts (Marcus Aurelius, Seneca, Epictetus)
  in careful original/simple translations + affirmations we write. Daily
  quote by same date-seed method.
- **Guided series:** Start with 12 series × 7–14 days (e.g. "7 Days of Calm",
  "Gratitude Week", "Facing Worry", "Morning Clarity", "Sleep Well",
  "Anger to Patience", "Grief, Gently", "Focus for Students", "New Parent",
  "Money Stress", "Loneliness", "Begin Again"). Grow via content packs.
- **Check-in question bank:** ~200 original questions with filters
  (Recommended / Gratitude / Stoicism / Productivity / Happiness) mirroring
  the researched customisation model.
- **Audio:** Original/licensed ambient loops + bells, opus-compressed,
  total ≤ 6 MB. Breathing pacing by tone + haptics, no voice needed.
- **Badges:** ~50 original badges (streak, mindful, journaling, secret).
- Every content item carries: id, language, theme tags, premium flag,
  version — so packs can update content without an app update.

## 7. Data, privacy, transfer

- **Storage:** Room/SQLite (content DB prepopulated + user DB), DataStore for
  prefs, media in app-private storage, compressed.
- **Encryption:** Optional encrypted DB (SQLCipher) keyed by PIN/biometric;
  export is an encrypted zip with a passphrase the user chooses.
- **Backup without cloud:** Export to file / SD card; scheduled reminder to
  back up monthly ("Your journal lives only here — save a copy").
- **Phone-to-phone transfer:** QR-paired Wi-Fi Direct / Bluetooth transfer of
  journal + settings for new-phone migration — critical where cloud backup
  doesn't exist. Also import from the researched app's export format if we
  want to welcome its existing users.
- **Deletion:** One-tap erase-all, per-profile.

## 8. Monetisation that works offline

- **Free forever:** Today, check-in, daily prompt/quote, free journaling,
  breathing basics, meditation timer, history, streaks, lock, export.
  The ritual is never paywalled — that's our growth engine.
- **Premium (one-time or yearly):** Full series library, all breathing
  patterns, extra soundscapes/themes, advanced stats, Reflection Coach
  deep mode, custom metrics. Sold via Play (online) **or signed voucher
  codes** (cash/UPI at a shop, school/NGO bulk licences, printed cards).
- **Pricing for remote markets:** Low one-time price > subscription
  (subscriptions fail offline and feel risky). Regional pricing, family pack
  (one voucher, profiles on shared phone), institutional licences.
- **No ads.** Ads need network and destroy trust/privacy positioning.

## 9. Growth in remote areas (offline loops)

1. **Share the app itself:** In-app "Share app" sends the APK via Bluetooth /
   WhatsApp / Nearby Share; content & language packs share the same way.
2. **Quote cards:** Beautiful image cards with app name + QR — forwarded on
   WhatsApp/status, printed for walls.
3. **Community challenges:** A code (e.g. `CALM7`) starts the same 7-day
   series for a whole class/group on the same dates — no server, shared
   ritual, poster + QR distribution via teachers/NGOs/health workers.
4. **Widgets + reminders:** Retention without push infrastructure.
5. **Distributor kit:** Poster, one-page guide in local language, voucher
   cards, SD-card bundle (app + Hindi pack + series pack).

## 10. Technical architecture

- **Android-first, native Kotlin + Jetpack Compose** (matches researched
  stack, best low-end performance, Glance widgets, WorkManager reminders).
  iOS later only if demand proves out.
- **Modules:** core (no network), content-pack manager (signature verify),
  voucher verifier (Ed25519), reflection coach (rules + theme tagger),
  transfer (Wi-Fi Direct/BT), optional online module (Play billing, opt-in
  reports) kept out of the core flavour.
- **Budgets:** APK ≤ 25 MB · RAM ≤ 150 MB typical · cold start < 2 s on
  2 GB device · zero network calls in core · battery: no periodic work
  except reminders/widgets.
- **Testing:** Airplane-mode test suite, low-end device lab (2 GB RAM,
  Android 8–10), shared-device/profile tests, voucher forgery tests,
  content-pack corruption tests, date-rotation tests (2026→2035).

## 11. Roadmap

**Phase 0 — Validate (1–2 weeks):** 10–15 user interviews (remote + urban),
Stitch screens for Today / Check-in / Library / Inspirations, content
writing sprint (365 prompts outline, 12 series), name + pricing test.

**Phase 1 — MVP (6–8 weeks):** Onboarding, Today, check-in + customisation,
daily prompt/quote rotation, free journal, breathing (6 patterns),
meditation timer (4 sounds), inspirations + favourites, history + search,
streaks/badges (20), reminders, 2 widgets, PIN lock, export/import,
English + Hindi, voucher unlock, share-app + quote cards.

**Phase 2 — Parity+ (6 weeks):** Full series library, 16 breathing patterns,
CBT thoughts, mood trends, weekly review, Reflection Coach, profiles,
phone-to-phone transfer, content packs, remaining widgets, premium polish.

**Phase 3 — Growth:** Regional language packs, community challenge codes,
distributor kit, institutional licences, optional on-device AI pack for
capable phones, opportunistic sync (only if users ask).

## 12. Success metrics (privacy-safe)

- North star: **ritual days per week per active user** (computed locally,
  shared only via opt-in aggregate report).
- D7/D30 retention, check-in completion rate, widget adoption, voucher
  redemption by channel, shares per user (quote cards / app shares),
  language-pack installs. No per-user tracking, no third-party SDKs.

## 13. Risks & open decisions

1. **Content rights** — clean-room writing is mandatory; budget real time for it.
2. **Name/branding** — cannot ship as "stoic."; needs its own name with the
   same calm promise (decide in Phase 0).
3. **On-device speech** quality varies by device/language — voice notes are
   the fallback, never a blocker.
4. **Voucher resale/fraud** — signed codes + one-device binding option;
   keep prices low enough that fraud isn't worth it.
5. **Medical positioning** — wellness/journaling only, no therapy claims,
   offline crisis signposting included.
6. **Who builds it** — native Android team vs. cross-platform; recommendation
   is native for size/performance/widgets.

---

*Next step options: (a) design the MVP screens in Stitch, (b) turn this into
a build-ready PRD + data model, (c) share this plan back with Muscular Coder
via Pikachu for his input.*

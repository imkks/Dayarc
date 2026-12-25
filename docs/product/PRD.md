# Dayarc — Stoic Journal: Product Requirements Document (Build-Ready)

| Field | Value |
|---|---|
| Working name | **Dayarc — Stoic Journal** (user decision 2026-12-25; trademark clearance still pending; "Sthir — स्थिर" retained as possible India-edition name) |
| Version | PRD v1.0, 2026-12-25 |
| Status | Ready for engineering estimation and MVP build |
| Sources | `OFFLINE-PRODUCT-UX-PLAN.md`, `MVP-DESIGN-BRIEF.md`, `design/DESIGN-NOTES.md`, research `01-features.md` + `06-content-data.md` (stoic. 2026.9 authorized-decompile research package) |
| USP | **Top-1% UX** — globally premium design/feel, that also works forever offline |
| Audience | International (English-first, localization-ready) **and** remote/low-connectivity users on low-end Android |
| Clean-room rule | Same feature set and product logic as researched app; **all** code, prompts, templates, quotes selection/translation, artwork, audio and copy are original or licensed. Never ship publisher content. |

---

## 0. How to read this document

- **MUST / MUST NOT** = release-blocking. **SHOULD** = do unless a documented
  reason exists. **MAY** = optional.
- Every MVP feature has acceptance criteria (AC) written as testable statements.
  QA signs off against AC, not against this prose.
- "Ritual" = the daily loop: Today → check-in → completion → optional
  breathing/meditation/journal. Nothing may block the ritual (see §3).
- Dates/times: all user-facing days are **local calendar days** in the device
  timezone at the moment of the activity. Stored instants are epoch millis UTC
  plus the UTC offset in effect, so travel does not rewrite history (§10.1).

---

## 1. Problem and opportunity

The researched app (stoic. 2026.9) proves demand for a Stoic daily-ritual
journal and proves the product is already local-first: 2,439 journal
templates, 1,898 daily prompts, 281 series, 3,705 questions, 2,391
quotes/affirmations, 69 badges, ambient/bell audio and fonts all ship bundled
on-device; there is no account, no journal sync and no content CDN. Only six
own-backend endpoints exist (AI inline-action, AI user-memories, vector
analysis, vector search, gift redemption, newsletter) plus store entitlement.

Its weaknesses are our opening:

1. **Cloud AI dependency** for mentors/memories/analysis — cost, privacy and
   connectivity risk.
2. **Expiring bundled schedules** — daily prompts end 2026-10-11, daily quotes
   2026-12-31 in the researched build.
3. **Generic wellness UX** relative to global best-in-class (Calm, Headspace,
   Day One). Design quality is the stated USP of Dayarc.
4. **No remote-market mechanics** — no offline purchase path, no
   phone-to-phone distribution/transfer, no shared-device profiles, heavy
   install for low-end devices.

**Verdict carried from the plan: ~95% feature parity is achievable fully
offline.** The only true loss is cloud AI, replaced by the on-device
Reflection Coach (§13).

## 2. Goals and non-goals

### 2.1 Goals (MVP, measurable)

| # | Goal | Measure (local/opt-in aggregate, §19) |
|---|---|---|
| G1 | Airplane-mode forever: every core flow works with zero network, zero account, no expiry | Airplane-mode test suite passes 100% on release candidate |
| G2 | Top-1% UX feel: premium editorial design, one hero moment per screen, quiet chrome | Design audit score ≥ 8.5/10 per core screen (checklist §7.4); cold start < 2 s on 2 GB RAM device |
| G3 | 3-minute daily ritual, one thumb | Median check-in completion ≤ 3 min in usability tests (n≥10, incl. 3 low-literacy) |
| G4 | International-ready | English-first; all strings externalized; RTL layout verified; pseudo-locale (+40% length) passes without truncation |
| G5 | Remote-ready | Install ≤ 25 MB; runs on Android 8+, 2 GB RAM; voucher purchase + share-app + content packs work offline |
| G6 | Privacy as a feature | Core flavour declares **no INTERNET permission**; journal never leaves device unless user exports/shares |
| G7 | Retention loop without push infrastructure | Widgets + local reminders shipped; streak/badge system fully local |

North-star metric: **ritual days per week per active user** (computed locally,
shared only via opt-in aggregate report, §19).

### 2.2 Non-goals (explicitly out)

- **No account, no cloud sync, no social feed/comments/leaderboards** in MVP
  or Phase 2. (Opportunistic sync is a Phase 3 decision gate, §6.3.)
- **No cloud AI.** No journal text is ever sent to a server in any flavour
  labelled "offline". Optional on-device model pack is Phase 3.
- **No ads, ever.** No third-party analytics/crash SDKs phoning home.
- **No medical/therapy claims.** Wellness/journaling positioning only, with
  offline crisis signposting (§18.4).
- **No copying** of researched app's content, artwork, audio, copy or code.
- **iOS is not MVP.** Android-first (native Kotlin + Compose). iOS decision
  after MVP retention proof; data model and content formats are designed
  portable (§10) so iOS is a client port, not a redesign.
- No remote push notifications (local reminders cover the need).

## 3. Product principles (non-negotiable, testable)

1. **Airplane-mode forever.** MUST work with network off, SIM removed, clock
   set to 2035. Release gate.
2. **No INTERNET permission in core flavour.** Optional online module
   (Play billing, opt-in reports) lives in a separate flavour, clearly
   labelled in store listing and Settings. The offline flavour is the
   poster promise: "Your journal never leaves your phone."
3. **Small and light.** APK/AAB install ≤ 25 MB (base, English); typical RAM
   ≤ 150 MB; cold start < 2 s on 2 GB device; no background polling; no
   blur/glass effects (low-end GPU).
4. **Never block the ritual.** No paywall, signup, update prompt, rating
   prompt, sync error or voucher prompt may interrupt Today/check-in.
   Monetization sits beside the ritual, never in it.
5. **Content never expires.** Deterministic date-seeded rotation (§12) over a
   renewable library. Same prompt/quote for everyone on the same local date.
6. **Speakable, tappable, readable.** TTS on prompts, voice input/note,
   icon+label everywhere, ≥48dp targets, sunlight-readable contrast,
   200% font scaling, dyslexia-friendly font option.
7. **Shareable without a server.** Quote cards as images; app + content
   packs shareable phone-to-phone; printed QR/voucher codes.
8. **English-first, localization-ready.** Short strings, no string
   concatenation, plural/date/number rules via ICU, RTL mirroring (§16).
9. **Free ritual forever.** Today, check-in, daily prompt/quote, free
   journaling, breathing basics, meditation timer, history, streaks, lock
   and export are never paywalled.

## 4. Personas

### 4.1 International

1. **Maya, 34, Berlin — premium wellness switcher.** Uses Calm/Day One,
   judges design in 3 seconds, pays for beauty + privacy. Needs: editorial
   polish, dark mode done properly, widgets, export she trusts, no account.
   Success: "This feels like a beautiful notebook, not another AI app."
2. **Diego, 27, Mexico City — Stoicism-curious professional.** Found Marcus
   Aurelius via social media; Spanish UI expected within Phase 2. Needs:
   guided series, quote posters to share, morning/evening structure,
   one-time price (subscription fatigue).
3. **Aisha, 41, Dubai — privacy-first, RTL.** Arabic localization + RTL
   mirroring must be first-class (Phase 2/3), PIN lock, no cloud. Needs:
   respectful copy, no religious assumptions in prompts, crisis signposting
   appropriate to locale.
4. **Kenji, 52, Osaka — older, larger text.** 200% font scaling, high
   contrast, simple navigation, voice input. Japanese localization Phase 3.

### 4.2 Remote / low-connectivity

5. **Ramesh, 29, rural India — low-end shared Android.** 2–4 GB RAM, 32 GB
   storage shared with family, data only in town, prepaid data expensive.
   Needs: ≤25 MB install, Hindi pack, per-profile PIN, voucher purchase with
   cash/UPI, Bluetooth share from a friend, works in bright sunlight.
6. **Fatima, 23, northern Nigeria — first-time journaling user.** Prefers
   speaking to typing; Hausa/English mix. Needs: audio prompts (TTS),
   voice-note entries, mood faces not text fields, large targets.
7. **Teacher/NGO distributor (community channel).** Installs for a class or
   village via Bluetooth/SD card/QR poster; runs a 7-day community challenge
   with a printed code; sells/redeems voucher cards. Needs: share-app,
   content packs, challenge codes, distributor kit (Phase 3), bulk licences.

Design for personas 1+5 simultaneously: premium enough for Maya, light and
forgiving enough for Ramesh. That tension is the product.

## 5. Information architecture and navigation

Bottom tab bar (4 tabs, icon + label, always visible except immersive
breathing/meditation and lock):

**Today · Library · History · Inspirations**

- Settings behind gear on Today (Stats/Badges, Lock & profiles, Your data,
  Language & packs, Premium/voucher, Appearance, Reminders, About).
- Typed route graph (Compose Navigation), deep links from widgets/
  notifications: `still://today`, `still://checkin/{slot}`,
  `still://prompt/today`, `still://quote/today`, `still://breathe/sos`,
  `still://series/{seriesId}`, `still://journal/new?quoteId=…`.
- Back behaviour: predictable; back from a tab root exits; back inside
  check-in goes to previous card (with autosave), never discards silently.
- Signature design devices (from design notes, keep): **Day Arc** (sun-path
  progress across morning/afternoon/evening), **ritual thread** (vertical
  morning→afternoon→evening connector), **quote-as-poster**, editorial date
  masthead, big honest streak numerals. Tokens: paper `#FAF6EF`, ink
  `#23201B`, clay `#B4552D`, sage `#5F7161`, hairline `#E7DECF`, white cards,
  20dp radius, 1dp hairlines instead of shadows, Newsreader-style serif
  display + Inter/Noto sans UI, base 17sp, never below 14sp. Dark:
  `#171512` bg, `#221E19` card, `#EDE6DA` ink, clay `#D97B4F`. Sunlight mode:
  black on white, maximum contrast.
- V1 tweak list is binding for native build: arc labels must not cramp
  (stack/shorten), streak numeral larger, tab labels single-language by user
  setting (no forced bilingual wrapping), Today folds above-the-fold ritual
  + swipeable board, check-in one-question-per-card, obvious horizontal
  scroll affordance, verified contrast ratios for clay/sage/muted text.

## 6. Scope: MVP vs Phase 2 vs Phase 3

### 6.1 MVP (Phase 1, target 6–8 weeks after content/design freeze)

Onboarding, Today/Day Arc, check-in + customisation, daily prompt/quote
rotation, free journal editor, guided series (12), Library, breathing
(6 patterns incl. SOS), meditation timer (4 soundscapes + bells),
Inspirations + favourites + share cards, History + FTS search, streaks +
badges (20), reminders, 2 widgets (daily quote, check-in), PIN + biometric
lock, export/import (encrypted), English + Hindi, voucher unlock,
share-app, sunlight + dark modes.

### 6.2 Phase 2 — Parity+ (~6 weeks)

Full series library growth, 16 breathing patterns, CBT thought records
(promoted, see §8.10), mood trends + weekly review, Reflection Coach
(§13), multi-profile shared-device support, phone-to-phone transfer
(§14.3), content-pack manager UI, remaining widgets (prompt, random quote),
custom metrics, "About me" card, stats depth, Spanish + Portuguese +
German + French localization.

### 6.3 Phase 3 — Growth (decision-gated)

Regional language packs (India: Marathi, Bengali, Tamil, Telugu, Kannada,
Malayalam, Gujarati, Punjabi; global: Arabic+RTL, Japanese, Indonesian,
Turkish — order by demand data), community challenge codes, distributor
kit + institutional licences, optional on-device AI pack for capable phones,
opportunistic sync (**only if users ask**; local copy remains source of
truth), iOS port decision, watch/lock-screen widgets.

### 6.4 Feature parity statement

MVP+Phase 2 = ~95% of researched feature set. Deliberate differences:
cloud AI mentors/memories/vector search → Reflection Coach + FTS + About-me;
server gift codes → signed vouchers; newsletter → dropped (in-app What's
New in packs); RevenueCat-only entitlement → Play billing **or** voucher,
cached forever, never re-validated in a way that locks out offline users.


## 7. UX requirements (top-1% bar)

### 7.1 Interaction rules

- One primary action per screen, bottom-anchored, one-thumb reachable.
- Every prompt has **Listen** (TTS) and **Speak** (voice input/note)
  affordances. Mood/scale questions use faces/sliders, not text fields.
- Skip is always visible and equal-weight in onboarding/check-in. No dark
  patterns: no confirm-shaming, no pre-ticked consent, no fake countdowns.
- Motion: 200–300ms fades/slides, spring physics for card transitions,
  shared-element quote→editor, breathing circle synced to haptics.
  **Reduced-motion setting disables all non-essential motion** (final state
  rendered immediately). No animation may delay input.
- Haptics: check-in completion (single soft pulse), breathing phase change,
  streak milestone. Respect system haptic setting; in-app toggle.
- Empty states teach one action ("Write your first entry"), never show a
  blank void or an upsell.
- Errors are local and recoverable: corrupt pack, failed import, wrong PIN
  each explain what happened and what is safe. Journal data loss is a P0 bug
  class; autosave on every keystroke batch (≤500ms debounce) with visible
  "Saved on this phone" state.

### 7.2 Visual rules

- No gradients, glassmorphism, stock photos, emoji icons, purple wellness
  clichés. Flat vector motifs only (arc, sun disc, branch, mountains, moon).
- One rich moment per screen; chrome stays quiet. Generous whitespace,
  fewer cards than typical wellness apps.
- Sentence case UI copy. Short strings (localization length, §16).
- Artwork must render fast on low-end GPUs and compress into the size budget.

### 7.3 Adaptive Today

Greeting, Day Arc sun position, primary CTA and ritual-thread state adapt to
local time of day and completion state: morning (check-in), afternoon
(midday reset/breathing), evening (reflection), night (wind-down, dark
suggestion). Past dates = review; future dates = preview of prompt/quote
only (no future check-in completion; streak integrity).

### 7.4 Design audit checklist (release gate per core screen)

Hierarchy in 3 seconds · whitespace discipline · typographic scale ·
token consistency · contrast ≥4.5:1 body text (≥3:1 large) · targets ≥48dp
with ≥8dp spacing · icon+label · localization length headroom · RTL mirror
correct · 200% font scale without overlap · sunlight readable · dark mode
designed not inverted · no slop tells (generic gradients, emoji icons,
lorem ipsum, inconsistent radii/shadows). Score each /10; ship bar ≥8.5,
no category below 7.

## 8. Functional requirements by feature (with acceptance criteria)

### 8.1 Onboarding + language picker (MVP)

Flow: language picker (audio sample per language) → 3 questions (what
brings you / biggest struggle / goal; chips, progress dots, Skip always
visible) → reminder time (morning/evening, "No thanks" equal weight) →
straight into first check-in. Notification permission requested **after**
first completion, with reason. No account, no paywall, no newsletter.

AC:
- [ ] First value (completed first check-in card) reachable in <60s median.
- [ ] Skipping every question still lands in a working Today with sensible
      defaults.
- [ ] Answers seed check-in template + suggested series; stored per profile.
- [ ] Language change applies immediately without restart/data loss; missing
      strings fall back to English, never show keys.
- [ ] No permission dialog before first completion.

### 8.2 Today board (MVP)

Editorial masthead (locale date), greeting, Day Arc with streak, primary
check-in CTA, ritual thread (morning/afternoon/evening states), daily
prompt card (Listen/Speak/Write), quote poster card (favourite, Reflect,
Share), SOS calm entry, date navigation (past review / future preview),
settings gear. Swipeable board cards; above-the-fold = ritual.

AC:
- [ ] Renders correct state for: nothing done / morning done / all done /
      past day / future day / streak at risk (evening, not done).
- [ ] Daily prompt/quote identical across devices for same local date and
      content version (§12), including in airplane mode and year 2035.
- [ ] Every card action deep-links correctly; widget/notification entry
      lands on the right card.
- [ ] No paywall/upsell element above the fold; premium suggestions, if
      any, below ritual and dismissible permanently.

### 8.3 Daily check-in + customisation (MVP)

Slots: morning / afternoon / evening. One question per card: mood faces,
gratitude, focus/intention, scale/binary metrics, selection, free text,
photo attach, voice note. Customise: reorder (drag), add from question
bank (filters: Recommended / All / Selected / Stoicism / Gratitude /
Happiness / Productivity), write custom prompt, add custom metric
(scale or binary; custom metrics premium in Phase 2, basic customisation
free). Completion → streak update → completion screen (§8.4).

AC:
- [ ] Autosave per answer; killing app mid-check-in resumes at same card
      with answers intact.
- [ ] Skip per question and whole check-in; skipped ≠ failed (no streak
      punishment copy).
- [ ] Editing a past check-in updates History/stats; future check-in cannot
      be completed.
- [ ] Customisation persists per profile/slot; removed questions keep
      historical answers readable.
- [ ] Full flow completable by voice + taps only (no typing) and by
      TalkBack alone.

### 8.4 Completion + share card (MVP)

Restrained celebration: streak numeral, week dots, shareable quote poster
card (1080×1350 PNG, app name + QR + "Works offline"), Share/Save,
optional 1-minute breathing invite, badge unlock if earned (quiet sheet,
no upsell inside celebration).

AC:
- [ ] Share card renders identically offline; contains no personal data
      unless user opts in (streak/day count toggle, default on for day
      count, journal text never included).
- [ ] Share via system sheet (WhatsApp etc.) and save to gallery both work;
      failure leaves user on completion screen with retry.
- [ ] Streak logic: local-day based, freeze rules §8.12, timezone travel
      does not double-count or erase (§10.1).

### 8.5 Journal editor — free writing + guided (MVP)

Empty page, title, rich text basics (bold/italic/underline/strikethrough,
heading/subheading/body), photo attach (compressed, app-private storage),
voice-note entry, quote-seeded entry ("Reflect on it"), guided template
flow (board cards from template components: info, question, multi-select,
quote, exercise link, feedback, quiz), autosave indicator, word count.

AC:
- [ ] No data loss on process death, rotation, low-memory kill (draft
      persisted ≤500ms after last keystroke).
- [ ] Media stored compressed (photo ≤ 500 KB target), originals not
      required; deleting entry deletes its media.
- [ ] Guided entry can be resumed/edited; template version pinned to entry
      so content updates never corrupt old entries.
- [ ] Editor fully usable at 200% font scale and with external keyboard.

### 8.6 Library, series, categories (MVP; growth Phase 2)

Featured, categories, 12 launch series × 7–14 days (e.g. 7 Days of Calm,
Gratitude Week, Facing Worry, Morning Clarity, Sleep Well, Anger to
Patience, Grief Gently, Focus for Students, New Parent, Money Stress,
Loneliness, Begin Again), continue-where-you-left-off, offline/pack-size
labels ("On this phone", "Hindi pack · 3.2 MB"), premium flags honest and
visible before tap.

AC:
- [ ] Series progress survives app update and content-pack update.
- [ ] Premium series show lock + price/voucher path; free preview day 1 for
      every series (try before pay).
- [ ] Library works with zero packs installed beyond base; pack content
      labelled with size before install.

### 8.7 Breathing (MVP 6 patterns; 16 Phase 2)

Patterns (original naming/configs): Box, Deep Calm, Awake, Energy,
Before Sleep, SOS Calm (MVP); + Unwind, Creativity, Pain Relief, Focus,
Before Eating, Lung Health, Rotate, Nap, Easy Calm, Before Exercise
(Phase 2). Config: pace, cycles. Animated circle, phase labels + count,
haptic + optional tone pacing, eyes-closed usable, finish early, history.

AC:
- [ ] Timing accurate ±100ms per phase over 5 min, screen off (audio/haptic
      continue), Doze/battery-saver respected without breaking session.
- [ ] SOS pattern reachable in ≤2 taps from Today and widget.
- [ ] Session saved to History/stats even if finished early (marked partial).

### 8.8 Meditation timer (MVP)

Duration, background soundscapes (MVP 4: rain, forest, ocean, white noise;
Phase 2: wind, fire, night, city…), per-sound volume, start/interval/final
chimes (bell/bowl/chime), feedback-or-skip after session, history. Audio:
original/licensed, Opus, total bundled ≤6 MB.

AC:
- [ ] Gapless loops, no clicks; mixing volumes persisted per profile.
- [ ] Timer accurate with screen off; ends with final chime even in
      battery saver; interrupted session recoverable.
- [ ] No premium sound is required to complete a satisfying free session.

### 8.9 Inspirations — quotes & affirmations (MVP)

Full-screen quote poster feed, filters (all, favourites, theme, philosophy:
Stoicism/Buddhism/Christianity/Taoism/Inspiring — original selection),
favourite, Listen (TTS), Reflect (journal on quote), Share card, background
themes. Daily quote = §12 rotation. Launch library: ≥600 quotes/affirmations
(public-domain texts, careful original/simple translation) growing via packs
toward researched scale (2,391) without copying selection.

AC:
- [ ] Feed paging smooth on 2 GB device (no jank >16ms frames in scroll
      test); favourites persist and filter correctly.
- [ ] Premium quotes (if any) never block daily quote; daily quote always free.
- [ ] Share card attribution correct (author, work where known).

### 8.10 Thoughts — CBT record (Phase 2, promoted in UX)

Thought → distortions (chips) → challenging thought → alternative thought,
emotions, mood before/after. Entry from SOS, Library and History. Copy is
supportive, non-clinical; no diagnosis language.

AC:
- [ ] Completable in <4 min; every field optional except the thought itself.
- [ ] Mood delta shown in History/weekly review; record exportable.
- [ ] Crisis signposting reachable from this flow (§18.4).

### 8.11 History + search (MVP)

Day-grouped paged history, filters (check-ins, journal, with photos, with
quote, breathing, meditation, thoughts, mood), entry detail view/edit/delete,
full-text search (SQLite FTS5), "On this day" resurfacing, jump to past day.

AC:
- [ ] Search over 5 years of daily entries returns in <300ms on 2 GB device.
- [ ] Delete is undoable (snackbar ≥5s) then permanent incl. media + FTS index.
- [ ] History correct after timezone travel and DST transitions (§10.1).

### 8.12 Stats, streaks, badges (MVP 20 badges; ~50 Phase 2)

Stats: current/longest streak, journals, check-ins, breaths/sessions,
meditations, words written, favourites, active days, mood trend (Phase 2).
Badges: streak/mindful/journaling/general/secret categories, locked preview
with progress, unlock celebration (no upsell inside). **Streak freeze:**
earn 1 freeze per 7 ritual days, max bank 3, auto-applied with clear
explanation, never sold as pressure mechanic.

AC:
- [ ] Stats recomputed from source data; no drift after import/edit/delete.
- [ ] Freeze application is transparent and reversible in explanation copy;
      streak never silently resets without a "welcome back" path (§8.15).
- [ ] Badge criteria evaluated locally, deterministically, offline.

### 8.13 Reminders + widgets (MVP)

Local notifications: morning, evening, theme-of-day, daily prompt; per-type
toggle + time; boot reschedule; exact-alarm permission handled gracefully
with fallback. Widgets (Glance): MVP daily quote + check-in; Phase 2 daily
prompt + random quote with refresh. Widget tap deep-links (§5).

AC:
- [ ] Reminders fire within ±2 min of set time after reboot, timezone
      change and DST; no reminder for an already-completed ritual.
- [ ] Notification copy contains no journal content (lock-screen safe).
- [ ] Widgets update at local midnight and after check-in completion;
      render on low-end launchers; respect dark/sunlight mode.

### 8.14 Lock, profiles, settings (MVP lock; profiles Phase 2)

PIN (4–6 digit) + biometric unlock, free (not premium). Auto-lock timeout
options. Phase 2: multiple profiles on shared device, each with own PIN/
biometric, journal, settings, streak; profile switcher on lock screen;
per-profile erase. Settings: appearance (light/dark/system/sunlight,
accent, font incl. dyslexia-friendly, text size), language & packs,
reminders, Your data (export/import/transfer/erase), Premium/voucher,
About/licences, What's New.

AC:
- [ ] Lock cannot be bypassed via back stack, recents thumbnail (content
      hidden), widget or notification tap.
- [ ] Wrong-PIN throttling with escalating delay; biometric fallback to PIN;
      forgotten-PIN path explains data consequence honestly (no backdoor).
- [ ] Profile data isolation verified by automated test (no cross-profile
      search/history/notification leakage).

### 8.15 Welcome back, weekly review (Phase 2)

After ≥4 days absence: warm welcome-back, no guilt copy, one-tap resume,
streak-freeze explanation if applied. Weekly review (Sunday card, local
generation): ritual days, mood trend, top themes, one quote, one suggested
series. Replaces cloud analysis honestly.

AC:
- [ ] Weekly review generated solely from local data; every number traceable
      to History; dismissible, never blocking Today.

### 8.16 Premium + voucher (MVP voucher; Play billing online flavour)

Free forever: §3.9. Premium: full series library, all breathing patterns,
extra soundscapes/themes, advanced stats, Reflection Coach deep mode,
custom metrics. One-time price preferred; regional pricing; family/
institutional licences. Purchase via Play (online flavour) **or** signed
voucher (§15). Entitlement cached locally forever.

AC:
- [ ] Paying user is never locked out by being offline, changing timezone,
      or store outage. Restore works when online; voucher works always.
- [ ] Paywall reachable only from deliberate premium taps/settings, never
      from ritual interruption; prices and terms shown before purchase;
      no fake discounts/countdowns.
- [ ] Refund/revocation handling does not delete user data.


## 9. User flows (end-to-end)

### 9.1 First open
Install (Play / Bluetooth / SD) → language picker (+audio) → 3 onboarding
questions (skippable) → reminder choice → first check-in (mood → gratitude →
focus) → completion + quote card → notification permission ask (with reason)
→ Today. Target <60s to first card, <3 min to completion.

### 9.2 Daily ritual (morning)
Widget/notification/Today → Day Arc shows morning pending → check-in cards →
completion (streak, share card) → optional daily prompt journal / breathing →
Today updated, ritual thread morning filled.

### 9.3 Evening reflection
Reminder → Today (evening state) → evening check-in (review, gratitude,
let-go) → quote poster → optional meditation timer → completion.

### 9.4 Bad day / SOS
Today SOS or widget → SOS Calm breathing (immediate start, no config) →
grounding exercise → optional CBT thought record → supportive close +
crisis signposting if distress language/flow indicates (§18.4). ≤2 taps to
breathing start.

### 9.5 Guided series
Library → series detail (days, duration, free day 1) → day session (board
cards) → completion → next day unlocked by calendar (or user-paced setting)
→ series completion badge.

### 9.6 Quote reflection
Inspirations/Today quote → Reflect → editor seeded with quote → write/speak →
save → History; Reflection Coach follow-ups offered (Phase 2, dismissible).

### 9.7 Share growth loop
Completion/Inspirations → share card preview → system share (WhatsApp/status/
etc.) or save image → recipient sees poster + QR → install (store or
phone-to-phone) → onboarding. No account or server in the loop.

### 9.8 Offline purchase
Premium tap or Settings → Premium → options: Play purchase (if online
flavour + network) **or** "I have a code" → enter/scan voucher → verified
on-device (§15) → premium unlocked instantly, receipt stored locally.

### 9.9 New phone / transfer
Old phone: Settings → Your data → Transfer → QR shown. New phone: onboarding
→ "I already use Dayarc" → scan → encrypted local transfer (§14.3) → journal,
settings, streak, entitlement restored → verify counts screen.

### 9.10 Content/language pack install
Settings → Language & packs (or Library pack label) → choose pack → source:
download (online), file/SD, Bluetooth share received → signature verified →
installed atomically → content available immediately, size shown, removable.

### 9.11 Shared device (Phase 2)
Lock screen → profile picker → PIN/biometric per profile → isolated Today.
Switch profile from Settings or lock. Notifications/widgets show no
profile content.

### 9.12 Backup reminder
Monthly (dismissible, never during ritual): "Your journal lives only here —
save a copy" → encrypted export (§14.2) to file/SD/share target.

## 10. Data model

### 10.1 Conventions

- IDs: UUIDv4 strings for user data; stable slug IDs for content
  (`prompt_en_0142`, `series_calm7_d03`) so packs/exports merge cleanly.
- Every user row: `id`, `profile_id`, `created_at_ms`, `updated_at_ms`,
  `tz_offset_min` (offset at creation), `local_date` (ISO `YYYY-MM-DD`,
  derived at creation, immutable) where day-scoped.
- Soft delete: `deleted_at_ms` nullable; hard purge after undo window /
  on erase. FTS index updated in same transaction.
- Content rows carry `content_version`, `language` (BCP-47), `pack_id`.
- Schema migrations: Room, explicit migration per version, tested from every
  shipped version; content DB and user DB separate files so content updates
  never risk user data.
- All enums stored as stable string codes, never ordinals.

### 10.2 Entities

**Profile** — `id, display_name, avatar_motif, pin_hash (Argon2id, §18),
biometric_enabled, language, created_at`. MVP: exactly one implicit profile;
schema multi-profile from day 1.

**Settings** (per profile, DataStore + mirrored row for export) —
`theme_mode (light/dark/system/sunlight), accent, font_family, text_scale,
dyslexia_font, haptics, reduced_motion, reminder_* (enabled+time per type),
auto_lock_min, onboarding_answers_json, about_me_text (Phase 2),
premium_entitlement_json, last_backup_at, analytics_opt_in (default false)`.

**Day** — `id, profile_id, local_date (unique per profile), mood_summary,
ritual_state_json (slot completion), streak_counted (bool), freeze_applied
(bool)`. Created lazily on first activity/view of that date.

**CheckIn** — `id, profile_id, day_id, slot (morning/afternoon/evening),
template_id + template_version, started_at_ms, completed_at_ms nullable,
status (in_progress/completed/skipped)`. Unique: one active check-in per
profile+date+slot (re-entry edits same row).

**CheckInAnswer** — `id, checkin_id, question_id (content or custom),
component_kind, value_json (text/number/bool/selection ids), voice_note_asset_id
nullable, answered_at_ms, sort_order`. Custom questions snapshot their text
into `question_text_snapshot` so history survives customisation changes.

**CheckInTemplate / CustomQuestion / CustomMetric** — per profile+slot
ordered component list; `CustomQuestion(id, profile_id, text, kind,
created_at)`; `CustomMetric(id, profile_id, name, kind (scale/binary),
scale_min, scale_max, unit_label)`.

**JournalEntry** — `id, profile_id, day_id, kind (free/guided/quote/
daily_prompt/voice), title, body_rich_json (structured spans, not HTML),
body_plain (FTS source), template_id+version nullable, quote_id nullable,
series_id + series_day nullable, word_count, created/updated, local_date`.
**EntryAsset** — `id, entry_id, kind (photo/voice), file_path (app-private),
mime, bytes, duration_ms nullable, created_at`.

**Template (content)** — `id, language, type (daily_prompt/prompt/standard/
lesson/checkin/quote_prompt/affirmation_prompt), title, components_json
(ordered: info/question/multi_select/quote/exercise_link/feedback/quiz/
welcome), theme_tags[], premium (bool), pack_id, content_version`.
**Question (content)** — `id, language, text, kind (text/selection/
multi/scale/binary), choices_json nullable, theme_tags[], filter_tags[]`.
**Series (content)** — `id, language, title, subtitle, cover_motif,
days_count, category, premium, pack_id, version`;
**SeriesDay** — `series_id, day_index, template_id`;
**SeriesProgress (user)** — `profile_id, series_id, current_day,
completed_days_json, started_local_date, completed_at nullable`.

**Quote (content)** — `id, language, kind (quote/affirmation), text, author,
source_work nullable, philosophy, theme_tags[], premium, pack_id, version`;
**QuoteUserState** — `profile_id, quote_id, favourite (bool),
discovered_count, last_seen_local_date`.

**BreathingSession** — `id, profile_id, day_id, pattern_id, pace,
cycles_planned, cycles_done, duration_sec, completed (bool), created_at`.
**MeditationSession** — `id, profile_id, day_id, duration_planned_sec,
duration_actual_sec, sounds_json (id+volume), chimes_json, feedback
nullable, completed, created_at`.
**MoodCheckIn** — `id, profile_id, day_id, value (1–5), label_code,
note nullable, context (checkin/standalone/thought_before/thought_after),
created_at`. (Check-in mood also writes MoodCheckIn for trending.)
**ThoughtRecord** — `id, profile_id, day_id, thought, distortions_json[],
challenging_thought, alternative_thought, emotions_json[], mood_before_id,
mood_after_id, created/updated`.

**Badge (content)** — `id, category, difficulty, criteria_json (kind:
streak_days/ritual_days/entries/breathing_sessions/meditation_minutes/
favourites/series_completed/secret… + threshold), title_key, motif`;
**BadgeEarned (user)** — `profile_id, badge_id, earned_at_ms, displayed
(bool)`. **StreakState** — derived + cached: `profile_id, current_streak,
longest_streak, last_ritual_local_date, freezes_banked, freezes_used_total`.
Derivation rule: ritual day = ≥1 completed check-in **or** guided/free
journal entry that local date (generous, habit-friendly); freeze covers a
missed day automatically if banked.

**ContentPack** — `pack_id, kind (language/series/audio/theme), language,
version, size_bytes, sha256, signature, installed_at, source
(bundled/download/file/share), removable (bool)`. Content tables reference
`pack_id`; uninstall removes only that pack's content, never user data
(entries pin template snapshots/ids and degrade gracefully).

**VoucherRedemption** — `id, profile_id, voucher_id (from signed payload,
§15), product_code, redeemed_at_ms, device_binding_hash nullable`.
Entitlement itself in Settings; redemption log prevents confusion, not DRM.

**Reminder / WidgetState** — derived from Settings + Day; no separate truth.
**AnalyticsCounter** (local only, §19) — `profile_id, event_code, local_date,
count`. No journal text, no identifiers.

### 10.3 Relations (summary)

Profile 1—N Day/CheckIn/JournalEntry/sessions/records/badges; Day 1—N
activities; CheckIn 1—N CheckInAnswer; JournalEntry 1—N EntryAsset;
Series 1—N SeriesDay N—1 Template; Template components reference Question/
Quote by id; Quote 1—N QuoteUserState; ContentPack 1—N content rows.
Foreign keys enforced; cascade only within user-data ownership (profile
erase), never from content to user rows.

## 11. Content specification (launch quantities)

Original/licensed only. Every item: id, language, theme tags, premium flag,
version (§10.2).

| Content | MVP launch | Growth path |
|---|---|---|
| Daily prompts | 365 (English) + 365 Hindi | Packs; rotation needs ≥365/language |
| Quotes + affirmations | ≥600 EN, ≥300 HI | Packs toward 2,000+ |
| Guided series | 12 × 7–14 days | +4/quarter via packs |
| Check-in question bank | ~200 | Packs |
| Breathing patterns | 6 | 16 Phase 2 |
| Soundscapes / chimes | 4 / 3, ≤6 MB Opus total | Packs |
| Badges | 20 | ~50 Phase 2 |
| Affirmation/quote poster themes | 4 | Packs |

Content QA: native-speaker review per language, reading-level check,
no medical claims, quote attribution verified against public-domain source,
premium split decided deliberately (free ritual never gated, §3.9).


## 12. Date-seeded rotation algorithm (prompts & quotes)

Requirements: deterministic, same for everyone on same local date, no server,
no expiry (works 2026→2035+), no repeats within a window, stable across app
updates unless content version intentionally changes, language-specific pools.

### 12.1 Algorithm (normative)

```
inputs: local_date (YYYY-MM-DD), pool = sorted content ids for
        (kind, language, premium=free for daily), content_version
epoch_day = days since 1970-01-01 for local_date (proleptic Gregorian)
cycle_len = pool.size                      # e.g. 365 prompts
cycle     = floor_div(epoch_day, cycle_len)
pos       = epoch_day - cycle * cycle_len  # 0..cycle_len-1
perm      = seeded_shuffle(pool, seed = hash("dayarc-rotation-v1",
                    kind, language, content_version, cycle))
item      = perm[pos]
```

- `seeded_shuffle`: Fisher–Yates driven by a specified PRNG (SplitMix64
  seeded from SHA-256 of the seed string, first 8 bytes little-endian).
  Implement identically on Android/iOS; golden test vectors in repo
  (dates: 2026-01-01, 2026-12-25, 2028-02-29, 2035-06-15 × prompt/quote ×
  en/hi) MUST match across platforms.
- Properties: within a cycle every item appears exactly once (no repeat for
  `cycle_len` days); boundary repeat across cycles prevented by rejecting a
  permutation whose first item equals previous cycle's last item
  (re-shuffle with `cycle` salt incremented, deterministic).
- Theme variety: pool pre-partitioned by theme; shuffle constrained so no
  theme repeats on consecutive days when pool size permits (swap-forward
  repair, deterministic). If constraint unsatisfiable, accept — never loop.
- Daily prompt and daily quote use independent seeds (`kind` differs) so
  pairings vary.
- Premium pools rotate separately for premium surfaces; **daily item is
  always from the free pool** (§3.9).
- Content update changing pool size/version changes future rotation only;
  past days resolve with the version pinned in Day/journal records where
  recorded, else current version (documented, acceptable).
- User may shuffle/skip today's prompt (personal override stored on Day);
  community default remains the seeded item (poster/challenge friendly).
- Community challenge codes (Phase 3) override pool+start date:
  `item = series_day[(local_date - challenge_start) mod days]`.

AC:
- [ ] Two fresh installs, airplane mode, same date/language → same prompt+quote.
- [ ] Simulated dates 2026→2035: no crash, no repeat within cycle, leap
      years correct.
- [ ] Golden vectors pass on Android (and iOS when built).

## 13. Reflection Coach (on-device AI replacement, Phase 2; lite in MVP)

Rule-based, fully on-device, no journal text leaves the phone. MVP lite:
template follow-up question after guided/daily entries. Phase 2 full:

### 13.1 Pipeline
1. **Theme tagging:** keyword/lemma dictionaries per language (curated,
   versioned in content packs) map entry text → themes (gratitude, anxiety,
   work, family, grief, anger, sleep, money, loneliness, courage, patience,
   nature, health, focus…) with weights; negation handling for common
   patterns ("not anxious" lowers anxiety). No ML model required; optional
   tiny classifier later only if size/accuracy justify.
2. **Quote matching:** pick public-domain quote whose theme tags best match
   top themes, excluding quotes seen in last 30 days (QuoteUserState).
3. **Socratic follow-ups:** 2–3 questions from curated per-theme banks,
   rotated deterministically by entry id hash (same entry → same questions),
   phrased gently, never diagnostic. E.g. anxiety → "What part of this is
   in your control today?" / "What would you tell a friend in this spot?"
4. **Weekly review synthesis:** template sentences filled from local stats
   (§8.15). Every claim traceable to data; no invented insight.
5. **About-me suggestions:** frequent theme/entity mentions proposed as
   editable facts ("You often mention: family, work"); user accepts/edits/
   deletes; nothing auto-saved as fact.

### 13.2 Rules
- Always labelled honestly: "Reflection prompts, generated on your phone"
  — never presented as a human, therapist or cloud AI. Mentor personas, if
  used, are framing ("In the spirit of Marcus Aurelius") with public-domain
  quotes only; no fabricated quotations.
- Dismissible everywhere; global off switch; never interrupts writing
  (offered after save/completion).
- Distress safety: self-harm lexicon match → supportive response +
  locale crisis resources (§18.4), no follow-up questions, no streak copy.
- Performance: tagging a 2,000-word entry <50ms on 2 GB device; dictionaries
  ≤1 MB/language in pack.
- Deep mode (premium): longer follow-up sets, theme trend view, related
  past entries via FTS+theme overlap (replaces vector search).

AC:
- [ ] Works in airplane mode; network monitor shows zero egress.
- [ ] Same entry → same output (deterministic); different themes → visibly
      different quote/questions in test corpus (≥50 labelled entries,
      top-theme accuracy ≥80% by human review).
- [ ] Crisis path triggers on test phrases in each shipped language and
      never on benign controls.

## 14. Export, import, encrypted backup, transfer

### 14.1 Export format (open, documented)
`.dayarc.zip` containing: `manifest.json` (format version, app version,
exported_at, profile display name, counts), `data.json` (all user entities
§10.2, stable ids), `media/` (entry assets), `README.txt` (human-readable
explanation + how to import). Plain JSON export also offered (data only)
and human-readable text export (entries by date) for trust/portability.
Import: validate manifest + schema version, preview counts, merge by id
(newer `updated_at` wins, conflicts listed), never overwrite silently,
atomic (all-or-nothing), media re-linked. Import from researched app's
export format: best-effort mapper if format permits (Phase 2, clean-room:
user's own data only).

### 14.2 Encrypted backup
Passphrase → Argon2id (memory ≥64 MB, iterations tuned ~1s on low-end) →
XChaCha20-Poly1305 (or AES-256-GCM via platform crypto) over the zip;
header stores KDF params + salt + format version. Wrong passphrase =
clean error, no partial data. Backup reminder monthly (§9.12). Export
targets: file/SD, share sheet, user-chosen cloud drive via system picker
(app itself still has no network in core flavour).

### 14.3 Phone-to-phone transfer (Phase 2)
QR code carries ephemeral public key + session id (no journal data).
Transport: Wi-Fi Direct preferred, Bluetooth fallback, local hotspot where
available. ECDH (X25519) session keys, encrypted stream of the §14.1 package,
progress + resume, checksum verification, counts-confirmation screen on both
devices, then optional erase-old-device prompt. Works with no internet,
no account, mismatched app versions within format compatibility.

AC (14.x):
- [ ] Round-trip: export → erase → import restores counts, streak, media,
      settings, entitlement; FTS search works immediately.
- [ ] Corrupt/truncated/tampered backup rejected atomically with clear error.
- [ ] Transfer of 5-year journal (≈2,000 entries + 500 photos) completes
      <10 min via Wi-Fi Direct; interruption resumes or restarts cleanly.

## 15. Voucher signing & verification (offline premium)

### 15.1 Design
- Issuer holds Ed25519 private key offline (HSM/cold storage, never in app
  or server). App bundles public key(s) with key-id for rotation.
- Voucher payload (compact, QR + human code): `version, voucher_id (128-bit
  random), product_code (premium_lifetime / premium_1y / family /
  institution_seat), issued_date, expiry_date nullable, channel_code,
  max_profiles`. Signature = Ed25519 over canonical payload encoding.
- Human code: Base32 (Crockford, no ambiguous chars) grouped 4-4-4-4…,
  checksum character, case-insensitive entry, paste/scan supported.
  Payload+signature sized to fit a printed card + QR.
- Verification on-device: parse → checksum → signature verify with bundled
  public key → product/expiry rules → unlock + store VoucherRedemption.
  **No network, no device fingerprint required.** Optional one-device
  binding only for institutional seats (binding hash stored locally;
  transfer flow moves entitlement, §14.3).

### 15.2 Threat model & rules
- Forgery: infeasible without private key. Key rotation: new key-id in app
  update; old vouchers remain valid (old public keys retained).
- Sharing/resale of a code: accepted risk at low price points (plan §8);
  mitigations are pricing, channel codes for attribution, institutional
  seat counts — not DRM that punishes honest offline users.
- Clock tampering for expiry: use monotonic-ish checks (max seen date stored;
  expiry grace 30 days, warning before lock, data never deleted).
- Revocation: only via app update denylist of voucher_ids (fraud batches);
  revocation never deletes journal data and offers support path.

AC:
- [ ] Valid voucher unlocks in airplane mode in <2s; forged/tampered/expired
      codes rejected with specific, kind error copy.
- [ ] Fuzzing parser (10k malformed codes) → no crash, no unlock.
- [ ] Printed card scan + manual entry both succeed in usability test
      (low light, low-end camera).

## 16. Localization architecture

- **Phase order:** MVP English (en, source) + Hindi (hi). Phase 2: Spanish
  (es), Portuguese (pt-BR), German (de), French (fr). Phase 3 by demand:
  Arabic (ar, RTL), Indonesian (id), Turkish (tr), Japanese (ja), plus India
  regional: Marathi, Bengali, Tamil, Telugu, Kannada, Malayalam, Gujarati,
  Punjabi. Each language = UI strings + content pack (prompts/quotes/series)
  + TTS/voice notes where platform supports; base install stays small.
- **Rules:** all strings externalized with translator context + screenshots;
  no concatenation; ICU MessageFormat plurals (CLDR categories), gender where
  grammar requires; locale date/time/number formatting (masthead, streaks);
  string length budget +40% (German) tested via pseudo-locale; Devanagari/
  Arabic/Japanese line-height and font fallback specified per script;
  Noto family coverage; numerals localized where customary, streak numerals
  remain tabular.
- **RTL:** full mirroring (layout, Day Arc direction, ritual thread, icons
  with directionality, swipe gestures); quote poster templates RTL variants;
  test with ar pseudo-RTL from MVP even before Arabic ships.
- **Cultural adaptation:** prompt/quote review per locale (religious/
  political sensitivity, grief/anger norms), crisis resources per country,
  pricing/voucher channels per market, calendar awareness (week start,
  weekend days for weekly review) via locale data.
- **Fallback:** missing translation → English, never blank/key; content
  fallback labelled ("Showing English prompts — Hindi pack available").

AC:
- [ ] Pseudo-locale (+40%, RTL) build passes screenshot tests on all core
      screens without truncation/overlap.
- [ ] Language switch preserves all data/state; mixed-language history
      remains readable/searchable.

## 17. Accessibility requirements

- WCAG 2.2 AA target: contrast §7.4, focus order logical, TalkBack labels
  on every control (icon+label visually and semantically), content
  descriptions for Day Arc/poster/breathing state announced politely.
- Touch targets ≥48dp, spacing ≥8dp; no gesture-only actions (every swipe
  has a tap alternative); drag reorder has move-up/down alternative.
- Font scaling to 200% without loss; dyslexia-friendly font option;
  sunlight high-contrast mode; dark mode; reduced motion; haptics optional;
  captions/text for all audio cues (breathing phase text + count).
- Voice path: TTS prompts, voice input/note, mood faces; full ritual
  completable without typing and without sight (TalkBack test script).
- Cognitive: one question per card, plain language (reading level ~grade 6
  for UI copy), consistent navigation, forgiving undo (delete, skip, freeze).

AC:
- [ ] TalkBack-only ritual completion in usability test; 200% font +
      sunlight + RTL combined screenshot pass; accessibility scanner clean
      (or documented exceptions) on core screens.

## 18. Privacy & security

### 18.1 Data posture
Journal data is local-only by architecture. Core flavour: no INTERNET
permission, no third-party SDKs, no advertising identifiers. Online flavour
(Play billing/opt-in reports) must not change journal data flows; store
listing + Settings state exactly what can leave the device (nothing by
default; export/share/report only by explicit user action).

### 18.2 Storage & lock
App-private storage; optional SQLCipher encrypted user DB keyed via
Android Keystore + PIN-derived key (Argon2id for PIN hash/verifier);
biometric unlock via BiometricPrompt; recents thumbnail obscured when lock
enabled; notification/widget content lock-safe (§8.13/8.14); erase-all is
cryptographic + file deletion, per profile.

### 18.3 Content-pack & voucher trust
Packs signed (Ed25519, separate key from vouchers), SHA-256 verified,
atomic install, rollback on failure; pack cannot execute code (data only,
schema-validated). Voucher spec §15. Share-app APK sharing uses system
share; signature continuity protects updates.

### 18.4 Safety
Wellness positioning only; no diagnosis/treatment claims in copy, store
listing or Coach output. Offline crisis resources per locale (bundled,
updated via packs), reachable from SOS/Thoughts/Coach distress path and
Settings. Age rating and content review per store policy.

### 18.5 Compliance readiness
GDPR/CCPA/DPDP posture by design (no collection = minimal obligations);
privacy policy states local-only architecture plainly; data export/delete
self-serve in-app (§14); licences screen for open-source + content credits.

## 19. Analytics (local / opt-in)

- Default: **local counters only** (AnalyticsCounter §10.2): ritual days,
  check-in completion, feature use counts, pack installs, voucher channel,
  share counts. Visible to user in Settings → Your data → "What Dayarc
  counts" with erase option.
- Opt-in aggregate report (online flavour only): user reviews exact payload
  (counts + app version + language + coarse device class; no journal text,
  no ids, no timestamps finer than week) and taps send. No silent egress,
  no background upload, opt-in revocable, default off.
- Crash handling: local crash log viewer; user-initiated share only.
- Product decisions use opt-in aggregates + usability research + store/
  voucher channel data; accept lower telemetry as the price of the promise.

## 20. Technical architecture & budgets

- Native Android, Kotlin + Jetpack Compose, Room (content DB + user DB),
  DataStore, WorkManager (reminders/backup nudge only), Glance widgets,
  FTS5 search, Media3/ExoPlayer or platform audio for soundscapes.
- Modules: `core` (no network), `content` (pack manager + signature),
  `coach` (rules/tagger), `voucher`, `transfer`, `online` (billing/reports,
  separate flavour), `design-system` (tokens/components from approved
  designs; native parity checks per screen).
- Flavours: `offline` (no INTERNET permission — flagship promise) and
  `store` (Play billing + opt-in report). Feature parity except purchase/
  report transport. CI asserts offline manifest has no INTERNET permission.
- Budgets (release gates): install ≤25 MB base EN; cold start <2s (2 GB
  device); Today scroll jank <1% frames >16ms; RAM ≤150 MB typical;
  battery: no periodic work except reminders/widgets; audio ≤6 MB bundled.
- Testing: airplane-mode suite; low-end device lab (2 GB RAM, Android 8–10
  + current); rotation golden vectors; voucher/pack forgery + fuzz;
  migration tests from every shipped schema; export/import/transfer
  round-trips; pseudo-locale/RTL/200%-font screenshot tests; TalkBack script;
  design-parity screenshot comparison vs approved designs.
- Content pipeline: authoring in structured files (JSON/YAML) → validation
  (schema, length, attribution, premium flags, reading level) → signed pack
  build → staged rollout via app update/pack. Content versioning independent
  of app version.

## 21. Monetization summary

Free ritual forever (§3.9). Premium one-time (preferred) / yearly option,
regional pricing, family + institutional licences, sold via Play or signed
voucher (cash/UPI/local channels). No ads. No subscription-required offline
failure mode. Pricing experiments must never gate the ritual or lock out
existing paying users.

## 22. Risks & open decisions

| # | Risk / decision | Mitigation / owner needed |
|---|---|---|
| R1 | Name "Dayarc" trademark/domain/store conflicts | Clearance search before public branding; fallback names held |
| R2 | Content rights / clean-room breach | Original writing only; attribution log; legal review of quote translations |
| R3 | Content volume/quality per language (365 prompts × languages) | Native writers, phased languages, pack growth; never machine-translate prompts without human edit |
| R4 | Top-1% UX bar vs low-end performance | Design tokens + budgets §20; parity checks; kill blur/heavy imagery |
| R5 | On-device speech quality varies by device/language | Voice notes fallback; TTS optional; never block ritual on speech |
| R6 | Voucher sharing/fraud; key compromise | §15 threat model; cold key storage; rotation + denylist path |
| R7 | Shared-device privacy breach | Profiles + lock AC §8.14; notification/widget hygiene |
| R8 | Medical positioning / crisis handling | §18.4 copy review; locale resources; store policy check |
| R9 | iOS demand vs Android-first focus | Decision gate after MVP retention; portable data/content formats |
| R10 | Sync requests from international users | Phase 3 gate; if built, opportunistic + local-source-of-truth, never account-required for ritual |
| D1 | Exact premium split + prices per market | Product decision before paywall build; free ritual fixed |
| D2 | Launch countries + voucher channel partners | GTM decision; distributor kit Phase 3 |
| D3 | Reflection Coach persona framing (named mentors vs neutral) | Design/content decision; honesty labelling §13.2 fixed |

## 23. Release criteria (MVP)

All MUSTs pass: airplane-mode suite · AC checklists §8 · design audit
≥8.5/core screen · budgets §20 · pseudo-locale/RTL/200% pass · TalkBack
ritual · export/import round-trip · voucher forgery/fuzz · content QA
(EN+HI) · privacy policy + store listing match actual data flows ·
offline-flavour manifest permission assertion in CI.

---

*Companion docs: `OFFLINE-PRODUCT-UX-PLAN.md` (strategy), `MVP-DESIGN-BRIEF.md`
+ `design/DESIGN-NOTES.md` (design system/screens), international design
notes when v2 lands. Product name: **Dayarc — Stoic Journal** (user decision
2026-12-25; trademark clearance still pending).*

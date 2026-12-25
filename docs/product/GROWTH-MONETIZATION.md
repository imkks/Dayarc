# Growth + Monetization Plan — International Offline Stoic Journal

**Positioning:** Top-1% UX is the USP. Two audiences, one product, one design
system: (1) global premium wellness users who compare us with Calm, Headspace,
Day One and stoic.; (2) remote / low-connectivity users on low-end Android,
often shared phones, cash economies, no card, no account. Offline-first,
no account, privacy by architecture ("your journal never leaves your phone").

**Core monetization idea:** *Sell depth, never sell the ritual.* The daily
check-in, daily prompt/quote, free journaling, breathing basics, lock and
export are free forever. Premium sells the full library, personalization and
craft. Price by market purchasing power, not by dignity: a user in Nairobi
gets the same Premium as a user in New York, at a local price.

> Estimates are marked *(estimate)*. Benchmarks are cited with URLs at the end.
> Store prices/taxes/FX must be re-verified at launch; competitor prices below
> were checked in search results in December 2026 and change often.

---

## 1. Market benchmarks (what we are pricing against)

| Reference | Price (US) | Note |
|---|---|---|
| stoic. Premium | $6.99/mo · **$39.99/yr** · $299 lifetime | Closest competitor; Premium+AI $12.99/mo · $99.99/yr |
| Headspace | $12.99/mo · **$69.99/yr** · student $9.99/yr · family $99.99/yr | Thin free tier |
| Calm | $16.99/mo · **$79.99/yr** (web) · family $119.99/yr · lifetime $499.99 | Sleep-led |
| Paid meditation range | roughly **$59.99–$129.99/yr** | Insight Timer/Aura ~$59.99, Happier $99.99, Waking Up $129.99 |

Conversion / retention benchmarks (RevenueCat State of Subscription Apps 2026,
2025 data, 115k+ apps; retention compilations from AppsFlyer/Adjust/Business of Apps):

- Health & Fitness median **download → paid by day 35: 2.9%** (top quartile > 6.2%).
- Health & Fitness median **install → trial (D30): 6.9%**; **trial → paid: 37.7%**
  (top quartile > 51.4%).
- Freemium median download → paid ≈ **2.18%** vs hard-paywall ≈ 12.11% (2025
  edition) — hard paywalls convert more but destroy trust/ratings for a
  privacy/wellness brand; we deliberately choose freemium + earned trial.
- **India & Southeast Asia trial → paid median ≈ 15%** (lowest region) — card
  friction and price sensitivity are real; hence vouchers + one-time passes.
- Health & Fitness retention is brutal: roughly **D1 ~20–27%, D7 ~8–10%,
  D30 ~3–5%** across datasets (iOS D30 3.9%, Android 3.4% in one AppsFlyer
  cut). Any D30 ≥ 8% is strong-performer territory.

Sources: see §13.

**Implication:** We cannot out-spend Calm/Headspace. We win on (a) design
craft people screenshot and share, (b) a genuinely free ritual (word of mouth),
(c) offline/privacy as a headline feature, (d) local pricing + cash vouchers
where competitors' card subscriptions simply don't work.

---

## 2. Pricing architecture

### 2.1 Free vs Premium

**Free forever (the ritual — never paywalled, never degraded):**
Today board, morning/evening check-in + customization basics, daily prompt,
daily quote + favourites, free journaling (rich text, photo, voice note),
history + full-text search, mood check-in, breathing (6 core patterns incl.
SOS), meditation timer (4 soundscapes), streaks/badges, CBT thought record,
PIN/biometric lock, profiles on shared phone, export/import, widgets,
reminders, **all language packs** (language is access, not a luxury),
sunlight/dark modes, accessibility features. No ads, ever.

**Premium (depth + craft):**
Full guided-series library (all series + new packs), all 16 breathing
patterns, full soundscape/chime library, Reflection Coach deep mode
(on-device follow-ups + weekly review depth), advanced stats & mood trends,
custom metrics + unlimited custom prompts/templates, premium themes/quote
poster styles, "on this day" + theme browsing depth, priority content packs.
Rule: if removing it would break a habit or lock a user's own data, it is free.

### 2.2 Plans (global storefront)

| Plan | US price | Why |
|---|---|---|
| **Premium Yearly** (hero) | **$49.99/yr** | Above stoic. ($39.99) to signal craft, below Calm/Headspace ($70–80) because we have no celebrity audio/server cost. ~$4.17/mo framing. |
| Premium Monthly | $7.99/mo | Flexibility; yearly = ~48% saving, honest anchor. |
| **Premium Lifetime** (one-time) | **$149.99** | Anti-subscription-fatigue wedge; fits offline/no-server story ("pay once, yours forever — like a book"). ~3× yearly, vs stoic. $299 / Calm $499.99. Expect lifetime to be a minority but high-trust, high-word-of-mouth SKU *(estimate)*. |
| Family (yearly) | $79.99/yr | Up to 6 seats via seat voucher codes (no account needed); shared-phone profiles already free, family = separate phones. |
| Student / hardship | 50% off yearly, self-declared in-app + voucher route | No document upload (privacy + offline). Abuse cost is low; goodwill is high. |
| Institution | Per-seat yearly, tiered (§8) | Schools, NGOs, employers, clinics (wellness, not therapy). |

**No weekly plans.** Weekly billing is a dark-pattern signal in wellness and
would cheapen a top-1% brand. **No fake discounts** ("90% off today only"),
no countdown timers, no crossed-out invented prices.

### 2.3 Earned trial (our conversion engine)

Instead of a card-first store trial on day 0:
1. User completes **3 check-ins** (any days) → unlocks a **14-day Premium pass,
   no payment method, works offline** (local signed timestamp; light-touch
   anti-reset, accept some leakage — trust > policing).
2. During the pass, Premium features are labelled gently ("Premium · 9 days
   left" in Library/Settings only, never inside the ritual).
3. Day 12–14: one calm invitation screen *after* a completion moment, with
   yearly / lifetime / voucher / "continue free" equal dignity.
4. Also offer standard store trial (7–14 days) on the paywall for users who
   prefer it. Trial length evidence: very short trials (≤4 days) convert
   materially worse; 5–9+ days is healthier for Health & Fitness.

Rationale: most conversions happen early, but our value moment is *the third
morning*, not the install minute. Earned trial turns retention into revenue
and generates the reviews/ASO that paid acquisition can't buy.

### 2.4 Regional pricing tiers

Auto FX conversion overprices emerging markets by ~2–3× in purchasing-power
terms (e.g. India price level ≈ 24% of US; Brazil ≈ 46%; Indonesia ≈ 30% on
World Bank-based comparisons). Rule of thumb from regional-pricing practice:
emerging-market prices at roughly **20–35% of US price**, manually set per
country in Play Console / App Store Connect, psychological local endings,
tax-inclusive display where required.

| Tier | Example markets | Yearly Premium (local, illustrative) | Monthly | Lifetime | Notes |
|---|---|---|---|---|---|
| **A — Full** | US, UK, DE, FR, NL, CH, JP, AU, CA, Nordics | $49.99 · £44.99 · €49.99 · ¥7,800 · A$79.99 | $7.99 equiv. | $149.99 equiv. | Hero markets for featuring/press |
| **B — Mid** | ES, IT, PT, PL, KR, TW, MX, CL, TR* | €34.99 · ₩49,000 · MX$649 *(estimates)* | Offered | ~3× yearly | *TR price-sensitive; review quarterly (FX) |
| **C — Emerging+** | BR, ZA, TH, MY, CO, PE, RO | R$119.90 · R899 · ฿899 *(estimates)* | Optional; push yearly/pass | ~3× yearly | Pix/UPI-style local payment via stores where available |
| **D — Access** | IN, ID, VN, PH, EG, NG, KE, PK, BD, NP, LK | ₹999 · Rp149.000 · ₱499 · ₦14,900 · KSh1,499 *(estimates)* | **Not offered** — yearly pass + lifetime only | ₹2,499 · Rp379.000 *(estimates)* | Card subscriptions fail here; vouchers/cash (§3) are primary |
| **Institutional / NGO** | Any, esp. Tier D | Per-seat from ~$2–6/yr at volume *(estimate)* | — | Site licence option | §8 |

Notes:
- Tier D yearly ≈ $10–14 equivalent: still meaningful revenue at volume,
  low enough for a teacher/health-worker to recommend without embarrassment.
- Remote voucher price can be *below* store price in Tier D (e.g. India
  village voucher ₹499/yr, ₹999 lifetime *(estimate)*) because there's no
  store commission and distribution is by trusted humans; keep store/voucher
  gap explainable ("community price") to avoid channel conflict.
- Review tiers quarterly; grandfather existing subscribers on price rises.
- Never region-lock content/language by tier. Same Premium everywhere.

### 2.5 Revenue sanity model *(all estimates, for planning only)*

Per 100,000 installs (blended global, freemium):
- Download → paid 2–3% (benchmark median H&F 2.9%) → 2,000–3,000 payers.
- Mix *(estimate)*: 65% yearly, 15% monthly, 15% lifetime, 5% family/institution.
- Blended net per payer after store fees/tax/regional mix: very roughly
  $18–32 first-year *(estimate)* → **$36k–$96k per 100k installs** first year.
- Therefore: organic/share-driven installs are the business; paid UA only
  works in Tier A with proven LTV, and only after D30 retention is proven.
- Voucher/institutional revenue is incremental and mostly commission-free.

---

## 3. Signed voucher / offline sales system

**Purpose:** Sell Premium where cards/stores don't reach: village shops,
schools, NGOs, clinics, coaches, printed gift cards, cash/UPI/Pix/M-Pesa to a
local reseller.

**Design:**
- **Ed25519-signed codes**, verified fully on-device with the app's public key.
  No server, no account, works in airplane mode forever.
- Payload: product (yearly / lifetime / family-seat / institution), issue
  batch + channel id, expiry of *redemption* (not of entitlement, except
  yearly term start), region hint, nonce. Human code: grouped base32,
  e.g. `STIL-XXXX-XXXX-XXXX` + QR on card/poster. Scan or type; large type,
  checksum character to catch typos, error messages in plain language.
- **Entitlement:** stored locally, survives offline; yearly term starts at
  redemption. Restore = re-enter code / transfer with encrypted export.
  Optional device-binding for institution batches (hash, no personal data).
- **Batches & channels:** every batch maps to a reseller/partner/campaign, so
  redemption counts (reported opportunistically when a device/partner syncs,
  or from reseller sales logs) give channel attribution without tracking users.
- **Reseller economics *(estimate)*:** 20–30% margin for shops/coaches,
  40–60% discount for NGO/school bulk, printed cards at cost + margin.
  Reconciliation: prepaid batches (pay upfront, no credit risk) for small
  resellers; monthly invoicing for institutions.
- **Fraud controls:** signature can't be forged; main risks are code sharing/
  resale and stolen card stock. Mitigations: one-redemption expectation set
  honestly (offline can't globally enforce single-use — don't pretend it can),
  batch caps, short redemption windows for promo batches, low Tier-D prices
  (fraud not worth it), reseller agreements, kill-switch = stop honouring a
  compromised *batch id* in future app/content-pack updates.
- **Support:** "Lost code" flow explains honestly what can/can't be recovered
  without an account; resellers keep sale receipts with batch + last-4.
- **Store-policy caution (important):** Apple/Google generally require IAP for
  digital goods sold *in* the app, and rules on externally purchased unlock
  codes vary by store, region and distribution type. Before launch: legal
  review; use store promo/offer codes where required in store builds; voucher
  entry may live in direct/institutional Android distribution and managed
  deployments. Never design to evade store policy — design channels that
  comply (gift cards, institutional licensing, direct distribution where allowed).

---

## 4. Paywall UX rules (protect the ritual + top-1% feel)

1. **Never** before first check-in, never during check-in/breathing/SOS,
   never on app open, never after a bad-mood entry (no monetizing distress).
2. Paywall appears only at *depth* moments: opening a Premium series, tapping
   a Premium soundscape/theme, earned-trial end, Settings → Premium.
3. One screen, everything visible: what Premium is (3–5 concrete lines with
   the actual series/artwork), yearly hero, monthly + lifetime visible without
   scrolling tricks, price + renewal + cancel terms in plain language, local
   currency, tax note. "Continue free" is a real button, same size family,
   no guilt copy ("No, I hate calm" is banned).
4. No countdowns, no fake scarcity, no pre-ticked boxes, no hidden close
   button (close is ≥48dp, top corner, immediate). Restore purchases + voucher
   entry on the same screen.
5. Show the craft: real quote-poster art, Day Arc motif, one honest line —
   "Premium funds new series and languages. Your journal stays on your phone
   either way."
6. After purchase: quiet celebration, immediate unlock, receipt/voucher
   details saved locally, "manage/cancel" deep link explained for when online.
   After decline: no repeat nag for ≥14 days; next invitation only at a new
   depth moment.
7. Accessibility: Dynamic Type to 200%, VoiceOver/TalkBack labels, contrast
   ≥4.5:1, reduced-motion variant, localized prices/dates, RTL mirroring.
8. A/B test only respectful variables: yearly vs lifetime hero order, earned-
   trial length (7 vs 14), series artwork, price tier within a market.
   Guardrail metrics: ratings, refund rate, D30 retention of decliners.

---

## 5. Growth loops (built into the product)

1. **Quote poster cards (primary loop).** Completion + Inspirations generate
   beautiful image cards (Day Arc, serif quote, small wordmark + QR/short
   link). One-tap share to WhatsApp/Instagram/Stories/status; works offline,
   sends when network returns. Design 6 poster styles (free: 2, Premium: all)
   so sharing itself advertises the craft. Target: ≥8% of weekly actives
   share ≥1 card/month *(estimate/target)*.
2. **Share the app.** "Share app" sends APK/install link + language/content
   packs via Nearby Share/Bluetooth/WhatsApp. In remote areas the installer
   is a person, not a store. Include version + checksum display for trust.
3. **Community challenges.** Codes like `CALM7`, `DAWN21` start the same
   series on the same dates for a class/team/family — no server, shared
   ritual, poster + QR distribution. Challenge completion card is shareable.
   Seasonal global challenges (New Year "21 Dawns", Ramadan evenings,
   back-to-school focus, Stoic Week) give press/ASO moments.
4. **Widgets + lock screen.** Daily quote, prompt, check-in, Day Arc streak.
   Retention without push infrastructure; every home screen is an ad the
   user chose. Prompt widget install *after* day-3 completion, with preview.
5. **Streak rescue, kindly.** Earned streak freezes, "welcome back" flow with
   no shame, weekly review card worth sharing. Retention copy is Stoic, not
   casino.
6. **Referral without accounts.** Share card/challenge carries a campaign
   code; new user entering it gets +7 days Premium pass, sharer gets a poster
   style when they next open the app (honour system, offline-friendly).
   No contact scraping, no invite spam.
7. **Content packs as events.** Monthly series/language pack drops (small,
   signed, shareable) create reasons to return, post and pitch featuring —
   without server cost.

Loop math to watch *(estimates)*: if 10% of actives share monthly and each
share yields 0.3 installs, K ≈ 0.03 — helpful, not viral. The real engine is
retention × rating × featuring/ASO; loops compound it. Don't promise virality.

---

## 6. ASO plan

- **Name/subtitle:** Brand + descriptor, e.g. "Still: Stoic Journal & Calm"
  (final name TBD; check trademark/store uniqueness). Keywords in subtitle/
  keyword field: stoic, journal, diary, gratitude, mood, breathing,
  meditation, daily quotes, mindfulness, offline, private.
- **Screenshots (the ad):** 6–8, first three sell the USP: (1) Today/Day Arc
  "A calmer day, beautifully" (2) quote poster "Wisdom worth sharing"
  (3) "Works offline. No account. Your journal never leaves your phone."
  Then check-in, library series, breathing, widgets, dark mode. Real UI,
  large type, localized captions for Tier A + top Tier D languages.
- **Preview video:** 20–30s, silent-friendly: dawn arc fills, check-in taps,
  poster shares, airplane-mode icon. Craft is the pitch.
- **Localization:** store listings in EN, ES, PT-BR, DE, FR, HI first; then
  ID, TR, JA, KO, AR (RTL screenshots). Localized keywords, not just translation.
- **Ratings engine:** prompt only after a completion high (day 7+ streak or
  series finish), in-app review API, never after SOS/bad mood. Reply to
  reviews weekly; fix top complaint monthly and say so in release notes.
- **Custom product pages / store experiments:** privacy angle vs design angle
  vs offline angle by market; measure conversion, keep winner per locale.
- **Category:** Health & Fitness (primary) — benchmark set above; test
  Lifestyle in some markets. Age rating, health-claims compliance: wellness
  journaling only, no diagnosis/treatment claims.

---

## 7. Launch plan

**Beta (weeks 1–6 of §11):** Closed beta 300–1,000 users across Tier A + Tier D
(TestFlight/Play closed track + direct APK for remote testers). Recruit via
Stoicism/wellness communities, design Twitter/X, Product Hunt upcoming page,
NGO/school partners. Success gates before public launch: crash-free ≥99.5%,
first-check-in completion ≥60% of installs *(target)*, D7 ≥12% *(target)*,
paywall comprehension in 5-user tests per locale.

**Featuring angle:** Nominate in App Store Connect **at least 3 weeks ahead**
(Apple guidance: minimum ~2 weeks, up to 3 months for wider consideration).
Editors weigh UX, UI design, innovation, uniqueness, **accessibility and
localization**, and the product page. Our pitch, one dated moment:
*"A Stoic journal designed like a printed book — works fully offline, no
account, in [N] languages, built for low-end phones and bright sunlight."*
Prepare: nomination copy, In-App Event (launch challenge "21 Dawns"),
localized product page, accessibility statement (Dynamic Type, VoiceOver,
contrast, reduced motion), press kit with poster art. Google Play: pitch via
Play Console featuring/collections where eligible; emphasize offline size,
Android widgets, emerging-market pricing.

**Product Hunt:** Launch after featuring nomination is in (don't burn the
moment). Angle: "The anti-subscription Stoic journal — top-1% design, works
in airplane mode forever, pay once if you love it." Maker story + design
process post + lifetime launch offer (honest, time-boxed, no fake anchor).

**Press/creators:** Design press (design blogs, app-design newsletters),
Stoicism creators/podcasts, privacy/tech press (no-account/no-tracking),
wellness creators in ES/PT/HI. Send: poster-card kit, 60-second demo video,
founder note on remote distribution. No paid reviews; offer Premium/lifetime
codes transparently.

**Launch offers (honest):** Launch month lifetime at introductory price
(labelled as such), student/hardship 50%, institution pilot free for first
term for 10 partners. No "lifetime 90% off forever" theatre.

---

## 8. Remote distribution kit + partnerships

**Kit (per distributor: teacher, health worker, NGO field staff, coach, shop):**
- Printed A3/A4 posters (local language): quote poster + QR + challenge code.
- One-page facilitator guide: install steps, first check-in script, privacy
  line, troubleshooting (storage, permissions), safeguarding note.
- SD card / USB bundle: app APK + language pack + series packs + poster PDFs,
  version-labelled, checksum printed.
- Voucher card stock (batch-coded) + simple sales log sheet + pricing card
  in local currency.
- WhatsApp-ready assets: quote cards, 30s demo video (small file), challenge
  announcement text in local language.
- Feedback route that works offline: paper tally (installs, challenge starts)
  photographed and sent when in coverage; monthly partner call.

**Partnerships (prioritized):**
1. NGOs / community health & education programmes (wellbeing component,
   safeguarding review, no medical claims).
2. Schools/universities (focus/gratitude series, student pricing, exam-season
   challenge).
3. Employers with frontline/remote workforces (per-seat, offline-friendly).
4. Libraries, bookshops, stationery/mobile shops (voucher resale, posters).
5. Faith/community groups where Stoic content is welcome (opt-in framing,
   philosophy not religion).
6. Device/OEM and carrier bundles in Tier D (preinstall/content-pack deals) —
   later, only with privacy terms intact (no data sharing).
7. Design/wellness creators + Stoicism communities (global, §7).

**Institutional pricing *(estimates)*:** 25–100 seats: Tier A $24/seat/yr,
Tier D $6/seat/yr; 100–1,000: $16 / $4; 1,000+: $10 / $2–3 or site licence.
Includes facilitator guide, challenge codes, batch vouchers, aggregate
(partner-reported) participation counts — never individual journal data.

---

## 9. Metrics dashboard + targets

**Privacy-safe measurement:** store consoles (installs, conversion, revenue,
ratings), voucher batch redemptions by channel, partner tallies, and
**opt-in, user-visible aggregate reports** from the app (counts only: ritual
days, shares, widget use — no entry text, no identifiers). No third-party
analytics SDKs in core build. Accept coarser data as the price of the promise;
make decisions on cohorts and experiments, not surveillance.

| Metric | Benchmark context | Launch target (90 days) | Stretch | Why |
|---|---|---|---|---|
| Install → first check-in | — | ≥60% | ≥75% | Onboarding <60s, no account |
| D1 / D7 / D30 retention | H&F ~20–27% / 8–10% / 3–5% | 30% / 15% / 8% | 35% / 20% / 12% | Ritual + widgets + earned trial |
| Ritual days / week (actives) | North star | ≥3.5 | ≥4.5 | Habit, not opens |
| Widget adoption (actives) | — | ≥25% | ≥40% | Offline retention surface |
| Share rate (actives/mo) | — | ≥8% | ≥15% | Poster loop |
| Install → trial/pass start | H&F install→trial 6.9% median | ≥12% (earned pass) | ≥20% | 3-check-in unlock |
| Trial/pass → paid | H&F 37.7% median; IN/SEA ~15% | ≥30% Tier A, ≥15% Tier D | ≥45% / ≥25% | Value before ask |
| Download → paid (D35) | H&F 2.9% median, freemium ~2.18% | ≥2.5% blended | ≥4% | Lifetime + vouchers help |
| Rating | — | ≥4.7 (≥500 ratings) | ≥4.8 | Featuring + ASO |
| Refund rate | — | <2% of orders | <1% | Honest paywall |
| Voucher share of Tier-D revenue | — | ≥40% | ≥60% | Cash channel works |
| Crash-free, APK size, cold start | Plan budgets | ≥99.5%, ≤25MB, <2s on 2GB | — | Low-end promise |

Review cadence: weekly cohort sheet (installs by channel/locale, retention,
conversion, revenue by tier/channel, rating themes); monthly pricing/pack
review; quarterly regional-tier + partner review. Kill criteria: if D30 <4%
after two onboarding iterations, fix product before spending on growth.

---

## 10. What we will NOT do

No ads. No selling/sharing journal data. No dark patterns (weekly plans,
fake discounts, guilt copy, hidden close). No paywalling language,
accessibility, lock, export, or the daily ritual. No medical/therapy claims.
No growth tactic that requires an account or breaks airplane-mode forever.

---

## 11. 90-day plan (week by week)

Assumes MVP build is underway; growth work runs parallel to design/build.

| Week | Focus | Key outputs |
|---|---|---|
| 1 | Positioning + pricing lock | Name/trademark check, tier table v1, free/Premium split signed off, paywall rules into design brief |
| 2 | Store foundations | Developer accounts, listing copy EN, screenshot set v1, privacy labels, featuring nomination draft |
| 3 | Beta recruit | 300–1,000 testers (Tier A + D), partner shortlist (10 NGOs/schools), feedback form (opt-in) |
| 4 | Beta launch | Closed beta live, facilitator guide + poster v1, voucher batch #1 (test), daily bug triage |
| 5 | Onboarding/retention sprint | First-check-in funnel fixes, widget prompt timing, earned-trial tuning |
| 6 | Localization + ASO | ES/PT-BR/DE/FR/HI listings + screenshots, keyword research per locale, custom product pages |
| 7 | Featuring + press prep | Submit featuring nomination (≥3 wks before launch), In-App Event, press kit, creator list + outreach wave 1 |
| 8 | Paywall + pricing test | Paywall A/B (hero order, trial length), regional price verification in consoles, refund/support flows |
| 9 | Partner pilots | 5–10 institution pilots start, distributor kits shipped, challenge `DAWN21` ready |
| 10 | Launch rehearsal | Release candidate, airplane-mode + low-end device pass, store review submission, PH page + launch post drafted |
| 11 | **Public launch** | Stores live, PH launch, press/creator wave 2, launch challenge starts, daily ratings/review replies |
| 12 | Optimize | ASO experiment read, paywall read, top-complaint fix release, partner tally #1 |
| 13 | Compound | Content pack #1 (new series + language), featuring nomination for update/event, 90-day metrics review + next-quarter plan |

---

## 12. Risks / open decisions

1. **Store policy on vouchers** — legal review before building redemption into
   store builds (§3). Fallback: store promo codes + institutional direct deals.
2. **Name/trademark** — "Still" is a working name; clearance + store search
   uniqueness required. Keep Sthir as possible India-edition name.
3. **Lifetime cannibalization** — cap launch lifetime promotion; monitor mix;
   lifetime buyers get all future packs (promise must be funded by volume).
4. **Regional price arbitrage** — accept some; don't punish users with
   region locks that break travellers/remote users.
5. **Content cost** — Premium value = series/language pipeline; budget writers/
   translators per pack, or Premium churns after year one.
6. **Measurement blindness** — privacy stance limits funnel data; invest in
   beta interviews + partner tallies to compensate.

---

## 13. Sources

- Competitor pricing (stoic. $39.99/yr Premium, $99.99/yr Premium+AI, $299
  lifetime; checked Dec 2026): https://www.aeolists.com/blog/best-journal-app/
  and https://goodlisticle.com/blog/apps-for-mental-health-journaling
- Calm $79.99/yr, Headspace $69.99/yr, paid meditation range $59.99–$129.99/yr:
  https://www.wplegible.com/blog/best-meditation-apps/ and
  https://healthierdaily.com/meditation-apps-calm-headspace-review
- RevenueCat State of Subscription Apps 2026 (H&F download→paid 2.9%,
  install→trial 6.9%, trial→paid 37.7%, India/SEA trial→paid ~15%):
  https://www.revenuecat.com/state-of-subscription-apps and summary
  https://www.rirlift.com/blog/fitness-app-statistics/
- Freemium vs hard-paywall download→paid (2.18% vs 12.11%, 2025 edition):
  https://www.rocketshiphq.com/revenuecat-state-of-subscription-apps-2025-summary/
- Retention benchmarks (H&F D30 ~3–5%; iOS 3.9% / Android 3.4% AppsFlyer cut):
  https://www.braze.com/resources/articles/mobile-app-retention and
  https://phiture.com/mobilegrowthstack/managing-retention-rate-benchmarks-and-expectations/
- Regional/PPP pricing (India ~24% of US price level, Brazil ~46%, Indonesia
  ~30%; emerging prices ~20–35% of US): https://appranker.net/blog/google-play-pricing-by-country
  and https://www.stora.sh/blog/2026-04-16-app-store-regional-pricing-localization-guide
- App Store featuring nominations (≥3 weeks lead, editors weigh UX/design/
  accessibility/localization/product page):
  https://launchindieapps.com/blog/get-ios-app-featured-on-app-store and
  https://apptune.io/blog/how-to-get-featured-on-the-app-store

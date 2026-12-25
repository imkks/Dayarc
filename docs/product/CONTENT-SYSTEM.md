# Still — Content System (International, Offline, Clean-Room)

Working name: **Still — Stoic Journal**. USP: top-1% UX. Content is the other
half of that promise: every prompt must feel written *for one person, today*,
in language simple enough to translate well and deep enough to return to.

**Clean-room rule (absolute):** All prompts, affirmations, series, questions
and microcopy in this system are original writing. We do not copy, paraphrase
closely, or adapt the researched app's templates/prompts/copy. Feature *types*
(daily prompt, guided series, check-in) are product logic; the words are ours.
Quotes come only from public-domain sources under Section 8.

Starter data: `content-starter.json` (60 prompts, 30 affirmations, 12 series
outlines, 30 check-in questions, taxonomy). It is the seed of the 365+ library,
not the finished library.

---

## 1. Taxonomy

Every content item carries: `id`, `language`, `themes[]`, `moods[]`,
`difficulty`, `length`, `premium`, `version`, `status`. No item ships untagged.

### Themes (6 core — daily prompt rotation is built on these)

| id | Theme | Stoic root | User promise |
|---|---|---|---|
| `gratitude` | Gratitude | Appreciating what is given | Notice what is already enough |
| `courage` | Courage | Virtue under difficulty | Do the hard right thing, smaller |
| `patience` | Patience | Acceptance, timing | Wait without wasting the wait |
| `perspective` | Perspective | Control vs. not-control | See the situation at its true size |
| `relationships` | Relationships | Social duty, kindness | Be easier to love, harder to offend |
| `purpose` | Purpose & Time | Mortality, role, craft | Spend the day like it counts |

Extension themes for series/packs (not in daily rotation until library is deep):
`calm`, `sleep`, `anger`, `grief`, `focus`, `money`, `parenting`, `loneliness`,
`health`, `work`. A theme enters daily rotation only at ≥60 approved prompts.

### Moods (for matching, never diagnosing)

`heavy`, `low`, `steady`, `light`, `bright` (the check-in scale), plus context
tags: `anxious`, `tired`, `angry`, `grieving`, `overwhelmed`, `bored`, `proud`.
Mood tags decide *which* prompt surfaces in SOS/weekly review. Copy never labels
the user ("you are anxious" ✗ → "for a racing mind" ✓).

### Difficulty (emotional depth, not reading level)

- `gentle` — safe on a bad day; concrete, sensory, present-tense. Default for
  new users, SOS, and heavy/low moods.
- `steady` — everyday reflection; some honesty required.
- `deep` — mortality, regret, identity, forgiveness. Never served on day 1,
  never after a heavy mood check-in, always skippable without penalty.

### Length

- `spark` — one line, ≤90 seconds (check-in cards, widgets).
- `standard` — one prompt + follow-up, 3–5 minutes (daily prompt default).
- `deep-dive` — multi-part, 10+ minutes (series capstones, Sunday review).

### Rotation (never expires)

`prompt = library[hash(isoDate + themeCycle) mod n]` with a 90-day no-repeat
window per user and same-prompt-for-everyone per date (community/poster feel).
Theme cycles by weekday so the week has rhythm (e.g. Mon purpose, Wed courage,
Sun gratitude + review) — final mapping set when library reaches 365. Works for
any future date on a phone that never updates; no schedule file to expire.

## 2. Daily prompts (60 in starter pack)

Structure: `id` (`prompt.<theme>.<nnn>`), `theme`, `difficulty`, `length`,
`moods[]`, `text` (the prompt), `followUp` (one gentle second question).
Rules: one idea per prompt; concrete before abstract ("Name one person…"
before "Reflect on kindness"); answerable in 3 sentences; no assumed religion,
family structure, job, climate, or wealth; readable at CEFR B1 English so
translation stays faithful; ≤28 words for `text`, ≤16 for `followUp`.

## 3. Affirmations (30 in starter pack)

First person, present tense, believable on a bad day. A Still affirmation must
pass the "worst Tuesday" test: if it sounds false when life is hard, rewrite it
smaller. ("I am unstoppable" ✗ → "I can do the next small thing" ✓.)
Tagged by theme + mood; served on completion screen, widgets, share cards.

## 4. Guided series (12 outlines in starter pack)

Each series: `id`, `title`, `promise` (one sentence, outcome not hype),
`days` (7–14), `difficulty`, `premium`, and a day arc (`day`, `title`, `focus`).
Arc shape: **arrive → notice → practice → friction → deepen → integrate → carry
forward**. Day 1 must be completable in 2 minutes; the hardest day sits at
~70% through, never last; final day always ends with a carry-forward ritual
(one line to keep, one practice to repeat). Series are the premium core;
first 3 days of every series are free.

Starter twelve: 7 Days of Calm · Gratitude Week · Facing Worry · Morning
Clarity · Sleep Well · Anger to Patience · Grief, Gently · Focus for Deep Work ·
The Steady Parent · Money Without Panic · Less Lonely · Begin Again.

## 5. Check-in question bank (30 in starter pack; target 200)

Structure: `id`, `slot` (`morning`/`midday`/`evening`/`any`), `filter`
(`recommended`/`gratitude`/`stoicism`/`productivity`/`happiness`/`calm`),
`type` (`text`/`scale`/`binary`/`choice`/`metric`), `text`, `hint` (example
answer starter, lowers blank-page fear). Rules: morning = intention, evening =
review, midday = reset; metric questions define unit + direction; every text
question has a voice-answer path; users can pin, reorder, and write their own.

## 6. Tone & voice

**Voice:** a calm friend who has read Marcus Aurelius and also done the dishes.
Warm, exact, unhurried. Short sentences. Concrete nouns. No hype, no shame,
no toxic positivity, no therapy-speak, no medical claims.

| Do | Don't |
|---|---|
| "One honest line is enough today." | "Unlock your best self in 7 days!!" |
| "That sounds heavy. Start smaller." | "Stay positive! Everything happens for a reason." |
| "What is actually in your control here?" | "Just let go of negativity." |
| "Skipped is fine. The thread holds." | "Don't break your streak!" |
| "For a racing mind, try this first." | "Your anxiety score is high." |

Microcopy rules: sentence case; verbs first on buttons (Write, Breathe, Share);
streak copy celebrates return, not perfection ("Welcome back — day 12 of
showing up"); errors apologise once and offer the next step; offline is a
feature, stated plainly ("Saved on this phone. Works without internet.").

## 7. Localization (transcreation, not literal translation)

- Source English is written for translation: B1 vocabulary, no idioms, no
  sports/culture metaphors, no puns, numbers/dates via locale formatters.
- Translators get intent notes per item (`intent` field in full library):
  what the prompt must *do*, what may change (examples, imagery, forms of
  address), what must not (the Stoic move underneath).
- Culture notes: gratitude/family prompts must work for collectivist and
  individualist readers; mortality content reviewed per market (directness
  varies); religious references only in clearly-labelled optional packs;
  seasons/weather imagery flagged for hemisphere swap; names in examples are
  localized, never left as Anglo defaults.
- Layout budget: strings expand +40% (German) — design truncates nothing;
  RTL (Arabic/Hebrew) mirrors layout, Day Arc direction reviewed with native
  speakers; Devanagari/CJK line-height tokens in design system.
- Launch order (by Stoicism/wellness demand + offline need): EN → ES, PT-BR,
  DE, FR → HI, ID, TR → JA, KO, AR. Each language is a signed content pack
  (UI strings + prompts + quotes), so base install stays small.

## 8. Quote sourcing rules

- **Authors:** public-domain Stoics only for the core library — Marcus
  Aurelius, Seneca, Epictetus, Musonius Rufus, Cleanthes. No living/recent
  authors, no "Naval-style" modern quotes, no unattributed internet quotes.
- **Translations:** use public-domain translations (e.g. Long, Casaubon,
  Higginson, Carter — verify edition dates per text) or commission our own
  simple-English renderings from those; never copy a modern copyrighted
  translation. Record `sourceWork`, `book/chapter`, `translator`, `editionYear`
  for every quote in the full library.
- **Integrity:** no fabricated quotes, no trimmed-to-reverse-meaning quotes,
  no merging two passages. If attribution is disputed, label it ("attributed
  to") or drop it. Paraphrases are labelled "after Marcus Aurelius", never
  presented as quotation.
- **Attribution format (UI):** quote in serif, then `— Marcus Aurelius,
  Meditations 4.3` in small caps sans. Share cards carry the same line plus
  "Still · Day N".
- Target library: 300 verified quotes (100/author core three), each tagged
  theme/mood/difficulty; daily quote by date-seed rotation like prompts.

## 9. Content packs, versioning, QA

- **Pack format:** signed JSON bundle (`packId`, `language`, `version`,
  `minAppVersion`, items with stable ids). Ids are forever; edits bump item
  `version`, never reuse an id for different meaning. Packs install via app
  update, download, SD card, or phone-to-phone share; signature verified
  on-device; corrupt pack = rejected, previous pack keeps working.
- **Premium flag** per item; free core (daily prompt/quote, check-in, first
  3 days of each series) is never retroactively paywalled.
- **QA checklist (every item, two reviewers):** originality check against
  clean-room rule · read aloud (TTS test) · B1 readability · worst-Tuesday
  test (affirmations) · difficulty/mood tags sane · no assumed religion/
  family/wealth/climate · translation intent note present · quote source
  verified (Section 8) · length limits · skip-safe (deep items).
- **Library targets:** MVP 365 prompts / 300 quotes / 120 affirmations /
  12 series / 200 check-in questions; then +1 series +30 prompts per pack,
  quarterly, per language as translation capacity allows.

## 10. What the starter pack proves

`content-starter.json` contains the taxonomy, 60 prompts (10 × 6 themes),
30 affirmations, 12 series arcs, and 30 check-in questions — enough to design
against real content, test rotation, and brief translators/writers. Next
content sprint: expand prompts to 365 (same voice rules), verify 300 quotes
with sources, write full day content for the first 3 series.

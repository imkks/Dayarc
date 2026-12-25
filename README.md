# Dayarc — Stoic Journal 🌅

**The calm ritual, without the cloud.**

Dayarc is an offline-first Stoic journal for Android, designed to top-1% UX
standards for an international audience — including people in remote and
low-connectivity areas. Your journal never leaves your phone: the core app
ships with **no INTERNET permission**, no account, and no analytics.

## Screenshots

| Today | Check-in | Completion | Library |
|---|---|---|---|
| ![Today](docs/screenshots/01-today.png) | ![Check-in](docs/screenshots/02-checkin.png) | ![Completion](docs/screenshots/03-completion.png) | ![Library](docs/screenshots/04-library.png) |

| Inspirations | Breathing / SOS | Onboarding | Journal editor |
|---|---|---|---|
| ![Inspirations](docs/screenshots/05-inspirations.png) | ![Breathing](docs/screenshots/06-breathing.png) | ![Onboarding](docs/screenshots/07-onboarding-language.png) | ![Editor](docs/screenshots/09-journal-editor.png) |

| History | Stats | Settings | Widgets |
|---|---|---|---|
| ![History](docs/screenshots/10-history.png) | ![Stats](docs/screenshots/11-stats-badges.png) | ![Settings](docs/screenshots/12-settings.png) | ![Widgets](docs/screenshots/14-widgets.png) |

*Design screens (Stitch). Native app follows the same system.*

## Features (v0.2)

- **Today** — editorial date masthead, animated Day Arc (sun-path ritual
  progress), real streak, ritual thread, deterministic daily prompt,
  quote poster, SOS calm entry
- **Daily check-in** — mood scale, gratitude, dignified Skip, completion
  with shareable quote card
- **Library** — 12 guided series with original vector covers, category filters
- **Inspirations** — dark swipeable quote poster feed, favourites,
  Reflect → journal, text-to-speech Listen
- **Breathing / SOS** — immersive patterns (16), one-clock circle +
  haptics, thought record
- **History + search**, journal editor with autosave
  ("Saved on this phone")
- **Onboarding** — language + goals, locale applied
- **Stats + badges, weekly review** — computed from your real entries
- **Widgets** — quote, Day Arc check-in, prompt, streak; `dayarc://` deep links
- **Reminders** — boot-safe, skip-if-completed, permission asked only
  after your first check-in
- **Content pack v1** — 180 original daily prompts, 60 affirmations,
  60 Stoic quotes (paraphrases labelled "after Author"), date-seeded
  rotation that never expires
- **6 languages** — English, Español, Português (BR), Deutsch, Français, हिन्दी
- **Themes** — light, dark, sunlight (high contrast)
- **Export** — journal JSON via share sheet

## Principles

1. **Airplane-mode forever** — every core flow works with zero network,
   zero account, zero expiry date.
2. **No INTERNET permission** in the core build — privacy by architecture.
3. **Small and light** — ~11 MB APK, designed for 2 GB RAM phones.
4. **Never block the ritual** — no paywall, signup or sync error may
   interrupt Today's check-in. The ritual is free forever.
5. **Top-1% UX is the USP** — editorial typography (Newsreader + Inter),
   warm paper/clay/sage palette, Day Arc signature, 48dp+ targets,
   TalkBack labels, sunlight-readable contrast.

## Tech

- Native Android, Kotlin + Jetpack Compose + Material3
- Room + DataStore, minSdk 26, targetSdk 35
- 46 unit tests (rotation, streak/freeze, vouchers, mood trends)

## Build

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requires JDK 17 and Android SDK 35. See `BUILD-NOTES.md` for details.

## Docs

- [PRD](docs/product/PRD.md) — product requirements + data model
- [Offline product & UX plan](docs/product/OFFLINE-PRODUCT-UX-PLAN.md)
- [Engineering + UX spec](docs/product/ENGINEERING-UX-SPEC.md)
- [Content system](docs/product/CONTENT-SYSTEM.md)
- [Brand + positioning](docs/product/BRAND-POSITIONING.md)
- [Growth + monetization](docs/product/GROWTH-MONETIZATION.md)

## Roadmap

- v0.3 — premium + signed vouchers, voice input/notes, PIN/biometric
  lock + shared-device profiles, meditation timer + soundscapes
- Later — content packs, phone-to-phone transfer, regional languages,
  native iOS

## License

All rights reserved for now. Content is original; Stoic quotes are from
public-domain authors, with modern paraphrases labelled as such.

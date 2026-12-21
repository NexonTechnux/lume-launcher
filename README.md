# Lume

A calm, open-source launcher for Android - a home screen that feels like light
through glass.

**Version 1.0.3.** Built with Kotlin and Jetpack Compose. GPL-3.0.

---

## What is here

- **A smart home** - messaging apps gather in a **Messages** folder, social apps
  in **Social**, LumeAI sits up front, and the rest is what you pin. The full
  app list lives in the drawer, not on the home screen.
- **Folders by drag & drop** - drag an app onto another app (or onto a folder)
  to group them; pull a folder taller to see everything. With an AI connected,
  one tap names the folder from its apps.
- **Every app, with its stock icon** - the drawer lists all launchable apps with
  the phone's own icons. Icons are cached in memory *and* on disk and preloaded,
  so pages never blink empty.
- **LumeAI** - connect Gemini, Groq, ChatGPT or Claude with your own API key and
  chat from the launcher: ask about the phone, get help, and let it open apps
  for you. The key never leaves the device except to the provider you chose.
- **Search, your way** - pick Google, DuckDuckGo, Bing, Brave, Ecosia, Startpage
  or Firefox in setup and settings. Google queries open in the Google app when
  it is installed.
- **System wallpaper** - changing the wallpaper in Lume changes the phone's
  wallpaper too.
- **Two looks** - liquid glass or pure Material 3. Choose in setup or settings.
- **Animations everywhere** - staggered entrances, spring presses, page
  parallax, rolling clock digits, dock bounce, wallpaper drift, drag & drop
  lift, icon-to-window open/close, animated folder sheets. All of it scaled by
  the phone's animation settings (including "remove animations").
- **25 procedural wallpapers** - Aurora, Dune, Mono, Bloom, Tide, Orbit, Ember,
  Frost, Meadow, Noon, Ink, Nebula, Sandstone, Glacier, Noir, Lagoon, Eclipse,
  Linen, Petal, Summit, Sakura, Cobalt, Amber, Mist and Lume (the developer's
  pick). Drawn at runtime: sharp at any resolution.
- **Smart wallpaper** - optionally let the wallpaper follow the time of day:
  light in the morning, any in the afternoon, dark in the evening and at night.
- **Backup and restore** - save everything as a `.lume` file (a JSON document
  with a Lume-only magic header, API keys excluded) and restore it from
  Settings ▸ About.
- **Community** - setup offers to star the GitHub repo and to join the
  [Telegram channel](https://t.me/LumeLauncher); both links live in Settings too.
- **Widgets** - a widget page on the home with **20 hand-drawn Lume widgets**
  (clock, analog clock, date, greeting, weather, next hours, calendar, quote,
  battery, storage, device, apps, LumeAI, notes, quick apps, search, updates,
  wallpaper, alarm, world clock) and hosting for **real Android widgets**.
- **Real weather** - pick a city in setup (or use your location) and Lume shows
  the current weather and the next 12 hours from Open-Meteo, with animated sun,
  moon, clouds, rain, snow, thunder and fog.
- **The drop editor** - long press the home: a drop falls, ripples, and the
  editor rises with widgets, wallpaper and settings.
- **AMOLED** - a switch turns every surface pure black for OLED battery savings.
- **Time zone aware** - choose a city during setup; the clock follows it.
- **Animated setup, One UI style** - a phone mock that scrolls from a generic
  launcher to Lume and zooms into the screen, then five animated steps with
  live language switching.
- **12 languages** - English, Italiano, Français, Español, Deutsch, Português,
  日本語, 한국어, 简体中文, Русский, العربية (RTL) and हिन्दी.
- **Settings app** - Appearance (light/dark, glass or Material, accent, glass
  intensity), Wallpaper, Home screen, Gestures, Language, Search engine, About.
- **Updates from GitHub** - checks the project's releases on every start,
  downloads a newer APK in the background and offers to install it.
- **"What's new" after an update** - the launcher tells you what changed.
- **A real launcher** - HOME intent, Home key, instant repaint when coming back
  from apps (the list is kept in memory, icons are cached).
- **Double tap to lock** (optional) through a small accessibility service.

## Install

Download the latest APK from the
[releases page](https://github.com/NexonTechnux/lume-launcher/releases), open it
and install. Then open **Lume** once and follow the setup; accept the launcher
role to use it as your home screen.

> The APK is signed with the project's release key. Updates only install over
> builds signed with the same key - keep the keystore safe if you fork it.

## Downloads

APK downloads from GitHub Releases (snapshot of 2026-12-21):

| Release | APK | Downloads |
| --- | --- | ---: |
| v1.0.2 | Lume-1.0.2.apk | 4 |
| v1.0.1 | Lume-1.0.1.apk | 5 |
| v1.0.0 | Lume-1.0.0.apk | 6 |
| v0.1.0-prototype | Lume-0.1.0-prototype.apk | 2 |
| **Total** | | **17** |

Live counters (they update themselves):

![total downloads](https://img.shields.io/github/downloads/NexonTechnux/lume-launcher/total)
![latest release downloads](https://img.shields.io/github/downloads/NexonTechnux/lume-launcher/latest/total)

## Build

Requirements: JDK 21, Android SDK with platform 37.0, internet for the first
dependency download.

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew :app:assembleDebug
# or, with keystore.properties present:
./gradlew :app:assembleRelease
```

On Termux, set `sdk.dir` in `local.properties` and keep the
`android.aapt2FromMavenOverride` line in `gradle.properties`.

## Project layout

```
app/src/main/java/app/lume/launcher/
  MainActivity.kt     the activity, HOME handling, update/news wiring
  SetupFlow.kt        the animated setup and its phone intro
  HomeScreen.kt       clock, pages, folders, drag & drop, dock, gestures
  AppDrawer.kt        the horizontal, searchable drawer
  AppWindow.kt        icon → window open/close animation
  SettingsApp.kt      the settings app, sections, wallpaper gallery
  LumeAI.kt           AI providers (Gemini, Groq, OpenAI, Claude) and chat
  Apps.kt             app repository, icon cache, dock, context menu
  HomeModel.kt        smart folders and the persisted home layout
  UpdateCenter.kt     GitHub release check + background download
  Search.kt           search engines and web-search intents
  WhatsNew.kt         the "what's new" page after an update
  Wallpapers.kt       the 20 procedural wallpapers + system wallpaper
  Components.kt       liquid-glass card, buttons, toggles, pickers
  Icons.kt            the hand-drawn UI icon set
  I18n.kt             all language tables
  Theme.kt            colors, type, composition locals
  Prefs.kt            persisted preferences
  Motion.kt           the system animation-scale bridge
  LockService.kt      optional accessibility helper for double-tap-to-lock
```

## Design notes

- **Wallpapers are code.** Each one is a `WallpaperSpec` painted on a Compose
  canvas at any size - and the same painting is reused, translated and blurred
  underneath glass cards.
- **Stock icons, instantly.** Icons are decoded once, stored as PNGs in the
  cache directory, kept in an LRU, and preloaded after the app list loads.
- **The phone sets the tempo.** `rememberMotionScale()` reads
  `Settings.Global.ANIMATOR_DURATION_SCALE` and every animation follows it.
- **Translations live in Kotlin** so the language can flip live.

## Roadmap

- Widgets (host support, resize, bind)
- Icon pack support and per-app overrides
- Notification dots and badges
- Reordering and folder editing
- Predictive back and proper task animations
- Backup/restore of settings

## License

GPL-3.0. See [LICENSE](LICENSE).

# Lume

A calm, open-source launcher for Android - a home screen that feels like light
through glass.

**Version 1.0.0.** Built with Kotlin and Jetpack Compose. GPL-3.0.

---

## What is here

- **Every app, with its stock icon** - the home screen pages and the app drawer
  list all launchable apps on the phone, with the icons the phone itself ships.
  Search, long-press for app info or uninstall.
- **Animations everywhere** - staggered icon entrances, springy presses,
  page parallax, a clock that rolls its digits, a dock that dips when the
  drawer opens, wallpaper drift, staggered drawer reveal, and app windows that
  grow out of the tapped icon and shrink back into it. Every duration is scaled
  by the phone's own animation settings (including "remove animations").
- **20 procedural wallpapers** - Aurora, Dune, Mono, Bloom, Tide, Orbit, Ember,
  Frost, Meadow, Noon, Ink, Nebula, Sandstone, Glacier, Noir, Lagoon, Eclipse,
  Linen, Petal, Summit. Drawn at runtime: sharp at any resolution, a few bytes
  each.
- **Liquid glass** - cards repaint the wallpaper beneath themselves, blur it,
  tint it and trace a light border (real blur on Android 12+).
- **Animated setup, One UI style** - five steps plus a welcome screen, spring
  transitions, progress bar, live language switching.
- **12 languages** - English, Italiano, Français, Español, Deutsch, Português,
  日本語, 한국어, 简体中文, Русский, العربية (RTL) and हिन्दी.
- **Settings app** - Appearance (light/dark, accent, glass intensity),
  Wallpaper, Home screen (grid, labels, dock), Gestures, Language, About, with
  search and animated pages.
- **Updates from GitHub** - on every start the launcher checks the project's
  releases, downloads a newer APK in the background through the system
  DownloadManager, and offers to install it (also in Settings ▸ About).
- **A real launcher** - declares the HOME intent, handles the Home key, keeps
  its app list in memory so it repaints instantly when you come back from an
  app.
- **Double tap to lock** (optional) through a small accessibility service.

## Install

Download the latest APK from the
[releases page](https://github.com/NexonTechnux/lume-launcher/releases), open it
and install. Then open **Lume** once and follow the setup; accept the launcher
role to use it as your home screen.

> The APK is signed with the project's release key. Updates only install over
> builds signed with the same key - keep the keystore safe if you fork it.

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
`android.aapt2FromMavenOverride` line in `gradle.properties` (Termux ships its
own aapt2).

## Project layout

```
app/src/main/java/app/lume/launcher/
  MainActivity.kt     the activity, HOME handling, package-change receiver
  SetupFlow.kt        the five-step animated setup
  HomeScreen.kt       clock, pages, dock, gestures, update banner
  AppDrawer.kt        the searchable drawer
  AppWindow.kt        icon → window open/close animation
  SettingsApp.kt      the settings app, sections, wallpaper gallery
  Apps.kt             app repository, icon cache, dock, context menu
  UpdateCenter.kt     GitHub release check + background download
  Wallpapers.kt       the 20 procedural wallpapers
  Components.kt       liquid-glass card, buttons, toggles, pickers
  Icons.kt            the hand-drawn UI icon set
  I18n.kt             all language tables
  Theme.kt            colors, type, composition locals
  Prefs.kt            persisted preferences
  Motion.kt           the system animation-scale bridge
  LockService.kt      optional accessibility helper for double-tap-to-lock
```

## Design notes

- **Wallpapers are code.** Each one is a `WallpaperSpec` (style, palette,
  light/dark) painted on a Compose canvas at any size. The same painting is
  reused, translated and blurred underneath glass cards, so the glass really
  shows the wallpaper behind it.
- **Stock icons, on demand.** App icons are loaded lazily from PackageManager
  and kept in an LRU cache; the app list itself lives in memory and refreshes
  only when a package changes.
- **The phone sets the tempo.** `rememberMotionScale()` reads
  `Settings.Global.ANIMATOR_DURATION_SCALE` and every animation duration is
  scaled by it.
- **Translations live in Kotlin** (`I18n.kt`) so the language can flip live,
  without recreating the activity.

## Roadmap

- Widgets (host support, resize, bind)
- Icon pack support and per-app overrides
- Notification dots and badges
- Folders, multiple home pages with reordering
- Predictive back and proper task animations
- Backup/restore of settings

## License

GPL-3.0. See [LICENSE](LICENSE).

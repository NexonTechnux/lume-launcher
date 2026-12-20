# Lume

A calm, open-source launcher for Android - a home screen that feels like light
through glass.

**Status: 0.1.0 prototype.** Everything below works in the prototype APK; the
roadmap lists what a stable release still needs.

---

## What is here

- **Animated setup, One UI style** - big quiet titles, pill buttons, springy
  step transitions, a five-step progress bar. The language can be changed
  *mid-setup* and every label switches instantly.
- **12 languages** - English, Italiano, Français, Español, Deutsch, Português,
  日本語, 한국어, 简体中文, Русский, العربية (RTL) and हिन्दी.
- **Home screen** - live clock synced to the system clock and to the 12/24h
  setting, localized date, greeting by time of day, search pill, app grid
  (4x5 / 5x5 / 5x6), page dots, dock and a swipe-up app drawer.
- **App drawer** - glass search field, real installed apps with their real
  icons, staggered entrance, drag-down to close.
- **Open/close animations** - an app window grows out of the icon's exact
  bounds (corners rounding away) and shrinks back into it. Durations are
  multiplied by the phone's own animation scale, so Lume moves in step with the
  system, including "remove animations".
- **15 minimal wallpapers** - Aurora, Dune, Mono, Bloom, Tide, Orbit, Ember,
  Frost, Meadow, Noon, Ink, Nebula, Sandstone, Glacier, Noir. They are *drawn*,
  not shipped as images: resolution-independent, a few hundred bytes each.
- **Settings app** - liquid-glass sections for Appearance (light/dark, accent
  color, glass intensity), Wallpaper, Home screen, Gestures, Language and
  About, with search and animated sub-pages.
- **Liquid glass** - glass cards repaint the wallpaper beneath themselves,
  blur it, tint it and trace a light border; on Android 12+ the blur is real.
- **A real launcher** - declares the HOME intent, lists launchable apps,
  launches them, and handles the Home key.
- **Double tap to lock** - optional, through a tiny accessibility service (the
  only way a launcher can turn the screen off without root).

## Screens

```
Setup wizard ──▶ Home ──▶ App drawer
                   │
                   ├──▶ Settings app ──▶ Wallpaper gallery / Languages / About
                   ├──▶ Wallpapers app
                   ├──▶ Clock app
                   └──▶ app preview windows (open/close animated)
```

## Build

Requirements: JDK 21, Android SDK with platform 37.0, internet for the first
dependency download.

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew :app:assembleDebug
```

The prototype APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

On Termux, add your SDK path to `local.properties` and keep the
`android.aapt2FromMavenOverride` line in `gradle.properties` (Termux ships its
own aapt2).

## Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then open **Lume** once to run the setup. To use it as your home screen, accept
the launcher role when asked (or Settings ▸ Apps ▸ Default apps ▸ Home app).

## Project layout

```
app/src/main/java/app/lume/launcher/
  MainActivity.kt     the activity, HOME handling, root navigation
  SetupFlow.kt        the five-step animated setup
  HomeScreen.kt       clock, grid, dock, gestures, animated wallpaper
  AppDrawer.kt        the searchable drawer
  AppWindow.kt        icon → window open/close animation
  SettingsApp.kt      the settings app and its sections
  Wallpapers.kt       the 15 procedural wallpapers
  Components.kt       liquid-glass card, buttons, toggles, pickers
  Icons.kt            the hand-drawn icon set
  I18n.kt             all 12 language tables
  Theme.kt            colors, type, composition locals
  Prefs.kt            persisted preferences
  DemoApps.kt         demo apps, installed apps, shared app screens
  Motion.kt           the system animation-scale bridge
  LockService.kt      optional accessibility helper for double-tap-to-lock
```

## Design notes

- **Wallpapers are code.** Each one is a `WallpaperSpec` (style, palette,
  light/dark) painted on a Compose canvas at any size. The same painting is
  reused, translated and blurred underneath glass cards, so the glass really
  shows the wallpaper behind it.
- **No icon pack needed.** The app icon set is drawn on a 24x24 grid.
- **The phone sets the tempo.** `rememberMotionScale()` reads
  `Settings.Global.ANIMATOR_DURATION_SCALE` and every animation duration is
  scaled by it.
- **Translations live in Kotlin** (`I18n.kt`) so the language can flip live,
  without recreating the activity.

## Roadmap to a stable launcher

- Widgets (host support, resize, bind)
- Icon pack support and per-app icon overrides
- Notification dots and a badges API
- Folder support on the home screen
- Multiple home pages, reorderable icons
- Predictive back and proper task animations on Android 14+
- Backup/restore of settings, per-app language via the system API
- Performance pass on low-end devices

## License

GPL-3.0. See [LICENSE](LICENSE).

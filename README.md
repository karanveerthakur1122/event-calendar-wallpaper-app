# Event Calendar Wallpaper

A battery-friendly Android **live wallpaper** that turns time into a dot-grid you
see every day: life in weeks, year/month progress, or a custom countdown. The
same renderer powers the in-app preview, the wallpaper, and exported images.

## Features

- **Calendar types**: Life in weeks, Year progress, Month progress, Custom countdown
- **Multiple event profiles** with quick switching and per-event editing
- **Customization**: shapes (dot, square, rounded, diamond, heart, star, cross),
  built-in themes + a full HSV custom color picker, columns, dot size/spacing,
  remaining-dot opacity, current-unit glow/color
- **Manual positioning**: pinch-to-zoom and drag-to-place the grid
- **On-wallpaper timer/clock** with 5 detail levels and adjustable position
- **Daily progress notification** at a time you choose (survives reboot)
- **Share** the wallpaper image or **save** it to the gallery
- **Battery friendly**: no animation loop — the wallpaper is a cached bitmap that
  is only regenerated when the day rolls over or a setting changes

## Project structure

```
app/src/main/java/com/eventcalendar/wallpaper/
  app/           Activities (Onboarding, Dashboard, Customize, Preview)
  logic/         ProgressCalculator + ProgressResult (pure date math)
  model/         EventConfig, enums (EventType, CalendarUnit, ShapeType)
  notification/  NotificationHelper, DailyReminderReceiver, BootReceiver
  renderer/      DotCalendarRenderer, RenderConfig, ThemeConfig
  storage/       PreferencesManager, EventStore
  utils/         DateUtils, EnumUtils, ShareUtils
  views/         DotCalendarPreviewView, ColorPickerView/Dialog
  wallpaper/     EventWallpaperService
```

## Requirements

- Android Studio (or command-line Gradle)
- JDK 11+ (the Android Studio bundled JBR works)
- Android SDK with API 34 (`compileSdk`/`targetSdk 34`, `minSdk 26`)

Create `local.properties` with your SDK path, e.g.:

```
sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

## Building

Debug build:

```
./gradlew assembleDebug
```

Run unit tests (pure-JVM date math and JSON):

```
./gradlew testDebugUnitTest
```

## Release signing

Release builds are signed only when a `keystore.properties` file exists at the
project root (it is git-ignored). If it is missing, the project still configures
and builds (unsigned).

1. Create a keystore once and keep it somewhere safe (losing it means you can no
   longer update the app on Google Play):

   ```
   keytool -genkeypair -v -keystore release.jks -alias eventcalendar \
           -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Copy `keystore.properties.sample` to `keystore.properties` and fill in the
   store path, passwords, and alias.

3. Build the signed artifacts:

   ```
   ./gradlew assembleRelease   # APK  -> app/build/outputs/apk/release/
   ./gradlew bundleRelease     # AAB  -> app/build/outputs/bundle/release/ (Play)
   ```

The release build runs R8 (`minifyEnabled` + `shrinkResources`) with the rules in
`app/proguard-rules.pro`.

## Privacy

All data (date of birth, event dates, settings) is stored **locally** in
SharedPreferences. The app has no network permission and sends nothing off the
device. Auto Backup is limited to the settings file via
`res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`.

## Permissions

| Permission | Why |
|-----------|-----|
| `POST_NOTIFICATIONS` | Daily progress reminder (Android 13+) |
| `RECEIVE_BOOT_COMPLETED` | Re-arm the daily reminder after reboot |
| `WRITE_EXTERNAL_STORAGE` (maxSdk 28) | Save image to gallery on older Android |

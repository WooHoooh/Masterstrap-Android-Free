# Masterstrap Free (Android ARM64 fork)

An independent, fully free fork of the **Masterstrap Android UI source**
([`Masterstrap/Masterstrap-Android`](https://github.com/Masterstrap/Masterstrap-Android), MIT).
The upstream snapshot was only a partial set of Java files and flattened resource files without a
Gradle project, manifest, or core classes. This fork rebuilds it as a complete, offline,
installable Android app for **ARM64 (arm64-v8a) devices only**.

- **Fork:** <https://github.com/WooHoooh/Masterstrap-Android-Free>
- **Package:** `com.masterstrap.free` (source package `com.masterstrap.rbx`)
- **Version:** `1.0.1-free` (versionCode 10001)
- **Min Android:** 8.0 (API 26), target/compile SDK 35
- **ABI:** `arm64-v8a` only

## No paywalls — every feature free

- No ads, no subscriptions, no billing code, no license-key checks, no upgrade prompts.
- No `INTERNET` permission. The app is fully offline.
- Every switch, dropdown, preset and editor action writes real FastFlags or real Android
  settings. Nothing is a placeholder.
- The proprietary Windows/closed-source engine of the old Masterstrap repository is **not**
  used. Its source was removed by upstream and relicensed; this fork only builds on the MIT
  Android UI source and public Roblox client settings.

## Features

- **Home screen:** live resolution, refresh rate, DPI, ABI and backend status; Save and launch;
  links to settings pages.
- **FastFlag page:** MSAA, FRM quality override, rendering mode, dynamic render resolution,
  texture quality, FPS-boost preset, low-poly meshes, low-texture mode, Android mesh cache,
  mesh preloading, part optimization, shadows, post-processing, grass, gray sky, FPS counter,
  GUI blur, DPI scaling and camera zoom. Each option maps to real Roblox flags
  (`FIntDebugForceMSAASamples`, `DFIntDebugFRMQualityLevelOverride`, `DFFlagTextureQualityOverrideEnabled`,
  `DFIntDebugDynamicRenderKiloPixels`, `DFIntTaskSchedulerTargetFps`, ...).
- **Game presets:** "All Game" (general performance) and "Rivals" (texture-overhead profile).
- **FastFlag Editor:** add, edit, delete, search, copy, export `ClientAppSettings.json`,
  import JSON (from text or a file) with conflict handling, and named local backups.
- **Launcher:** choose Global or VNG Roblox, set a frame-rate limit, see installed versions.
- **Appearance:** dark/light theme and force-portrait mode, applied immediately.
- **Resolution page:** see below.
- **About:** fork identity, license, component credits.

## Screen resolution — what actually works on Android

Android does not let a normal app change the display resolution directly. This fork implements
three honest layers through supported Android APIs:

1. **Per-window display mode (no privileges).**
   Reads the real display mode and modes list with `Display.getMode()` and
   `Display.getSupportedModes()`, and requests a supported mode for the app window with
   `WindowManager.LayoutParams.preferredDisplayModeId` (API 23+). The chosen mode is persisted
   and re-applied in every activity. Android treats this as a preference: most phones expose
   only one resolution mode, so the app reports what Android actually applied instead of
   pretending the change succeeded.

2. **System-wide custom resolution (Shizuku or root).**
   Uses Android's official `wm size WxH`, `wm size` and `wm size reset` commands through
   [Shizuku](https://shizuku.rikka.app/) (wireless-debugging shell UID, free and open source)
   or a root shell (`su`). The page:
   - detects the current physical size and any existing override (`Physical size:` / `Override size:`);
   - validates input (320–4096 px per side, at most 12 MP) and warns when the aspect ratio
     differs from the screen by more than 20 %;
   - verifies the change by re-reading `wm size`;
   - shows a 10-second **Keep / Revert** dialog and automatically restores the previous
     override (or resets it) if you do not confirm, if you leave the page, or if the app dies;
   - saves the previous override so **Restore previous** can restore it later;
   - reverts automatically and reports the error if `wm size` fails or does not take effect.
   Without Shizuku or root the page says so and never pretends to change anything.

3. **Roblox render resolution (FastFlag).**
   Sets `DFIntDebugDynamicRenderKiloPixels` (Automatic, 144p, 240p, 360p, 480p, 720p, 1080p →
   30/77/230/410/922/2074 kilo-pixels). This is the real flag Roblox uses to cap its internal
   16:9 render pixel budget while the Android UI stays at native size.

**How FastFlags are applied:** `Save and launch` writes the active flags to
`/data/local/tmp/ClientAppSettings.json` (mode 0644) through Shizuku or root, force-stops the
chosen Roblox app and starts it. Without a privileged backend the flags stay saved inside the
app and a dialog says they were not injected.

**Limitations:**
- Roblox restricts local FastFlags with an allowlist on newer versions; flags not on the
  allowlist may be ignored by Roblox. This is a Roblox limitation, not a paywall.
- `wm size` changes the whole display and needs Shizuku or root. Some devices/OEMs may ignore
  or restrict it; the app detects that and reverts.
- The status and navigation bars can overlap when an unusual `wm size` is active; revert
  restores the previous state.
- The release APK is signed with the standard Android debug key so it installs directly. It is
  not a Play Store upload key.

## Download

- **Rolling release:** <https://github.com/WooHoooh/Masterstrap-Android-Free/releases/latest>
  (`Masterstrap-Free-1.0.1-free-arm64-v8a.apk`, updated on every push to `main` by the workflow).
- **What changed in `1.0.1-free`:** fixed Shizuku command execution. Every command through
  Shizuku failed at once with "process hasn't exited" because the app used the Java default
  timed wait, which breaks on Shizuku remote processes. The app now uses Shizuku's own timed
  wait. This fixes `Save and launch` flag injection and the `wm size` resolution commands when
  Shizuku is connected.
- **Actions artifacts:** every run of the `Android ARM64 build` workflow uploads
  `masterstrap-free-arm64-v8a` containing the release APK, the debug APK and `SHA256SUMS.txt`.
- **Build it yourself:** run the workflow from the Actions tab (`workflow_dispatch`), or build
  locally as shown below.

Install the APK on an ARM64 Android 8.0+ device (allow installation from the browser/file
manager you download with). The APK contains only `lib/arm64-v8a/libmasterstrap_abi.so`, so
Android refuses to install it on 32-bit or non-ARM devices. The app also checks the ABI at
startup and shows a blocking dialog on unsupported devices.

## Build instructions

Requirements: JDK 17, Android SDK with platform 35, build-tools 35.0.0, NDK 27.0.12077973 and
CMake 3.22.1, plus Node.js 20 for the optional version-worker tests.

```bash
# 1. Optional: version endpoint worker tests
node --test

# 2. Unit + Robolectric tests and APKs
./gradlew testDebugUnitTest assembleDebug assembleRelease

# Outputs
# app/build/outputs/apk/debug/app-debug.apk
# app/build/outputs/apk/release/app-release.apk
```

`ANDROID_HOME` must point to the SDK (or create `local.properties` with `sdk.dir=...`, which is
gitignored). The GitHub Actions workflow `.github/workflows/android-build.yml` does the same
steps automatically: installs JDK 17, Node 20, Android SDK platform/build-tools, NDK and CMake
with the runner's `sdkmanager`, runs the worker tests, runs the Gradle tests, builds both APKs,
verifies the APK contains only `arm64-v8a` native libraries and no `INTERNET` permission,
uploads artifacts, and refreshes the rolling `latest` release on pushes to `main`.

## Repository layout

```
.github/workflows/android-build.yml   CI: tests, ARM64 APK build, artifact + release upload
app/build.gradle                      Android app module (AGP 8.7.3, NDK 27, arm64-v8a only)
app/src/main/AndroidManifest.xml      Offline app, no INTERNET permission, Shizuku provider
app/src/main/cpp/                     Tiny JNI ABI marker library (arm64-v8a)
app/src/main/java/com/masterstrap/rbx/
    App, MainActivity, SettingsActivity, BaseActivity, LaunchUi
    DisplayResolutionManager, ResolutionAdvisor, ShellExecutor, FlagStore, FlagJson,
    FlagPresets, GamePresets, LaunchController, NativeAbi, MasterstrapSettings, AppLogger
    UI/Elements/Settings/Pages/*      Settings pages (FastFlag, Editor, Games, Resolution, ...)
    UI/ViewModels/...                 Reflection-bound view models for the settings UI
app/src/main/res/                     Layouts, colours/themes (day + night), drawables, strings
app/src/test/java/...                 JUnit + Robolectric tests
src/index.js, test/index.test.js, version.json, wrangler.jsonc
                                      Kept upstream Cloudflare Worker for the version manifest,
                                      updated for this fork
package.json, package-lock.json       Upstream worker package metadata, renamed for this fork
gradle/, gradlew, gradlew.bat         Gradle 8.9 wrapper
```

## Changes compared with the upstream snapshot

The upstream snapshot was replaced, not patched:

- **Removed** (replaced by the structured Gradle project): old flattened `Extensions/`, `UI/`,
  `layout/`, `drawable*/`, `values/`, `font/` folders and the old `readme.md`.
- **Kept and updated:** the Cloudflare version worker (`src/index.js`, `package.json`,
  `package-lock.json`, `wrangler.jsonc`) and `version.json` now point at this fork and version
  `1.0.1`; its tests were extended.
- **Added:** complete Android Gradle project, manifest, ARM64-only JNI guard, all Java sources
  and UI, resources, tests, Gradle wrapper, `README.md`, `NOTICE.md`, `LICENSE` (MIT, copied
  from upstream), and `.github/workflows/android-build.yml`.
- **Rewritten UI page logic:** the upstream settings pages were snapshot stubs that relied on a
  missing engine. They were rebuilt so every control calls a real method on a real view model
  that writes real flags or Android settings. `FastFlagsEditor`, `Games`, `Resolution`,
  `Launcher`, `Appearance` and `About` pages are new implementations.

## Testing

Verified locally (this fork, `./gradlew testDebugUnitTest assembleDebug assembleRelease`):

- **50 unit and Robolectric tests pass**, covering FastFlag JSON parsing/encoding/normalization,
  flag store persistence, import conflict handling, backups, every FastFlag view-model control,
  both game presets, frame-rate limit flags, theme/orientation settings, custom resolution
  validation and aspect warnings, `wm size` parsing, the ARM64 guard, the home screen, settings
  navigation across all pages, back handling, editor search, and game preset application.
  `ShellExecutorTest` (14 tests) checks process timeouts, RC parsing, the chunked `printf`
  file-write commands and their `mv`/`chmod`/`test -s` finish step in a real shell, and full
  `runProcess` runs against a fake Shizuku remote process (stdout, exit code, timeout and
  destroy) whose `exitValue()` throws "process hasn't exited" while the command runs, like
  the real Shizuku server does.
- **8 version-worker tests pass** (`node --test`).
- **APK checks:** both APKs contain only `lib/arm64-v8a/libmasterstrap_abi.so`; release badging
  shows package `com.masterstrap.free`, version `1.0.1-free`, minSdk 26, targetSdk 35, and no
  `INTERNET` permission.

**Verified in GitHub Actions** (`Android ARM64 build` workflow, push to `main`): SDK/NDK/CMake
install, `node --test` (8/8), `./gradlew testDebugUnitTest` (50/50),
`assembleDebug assembleRelease`, the ARM64-only APK check, the no-INTERNET-permission check,
artifact upload (`masterstrap-free-arm64-v8a`), and the rolling `latest` release with both APKs
and `SHA256SUMS.txt`. The release APKs are checked again from the public release URL: the
checksums match `SHA256SUMS.txt`, the only native library is
`lib/arm64-v8a/libmasterstrap_abi.so`, badging shows `com.masterstrap.free` / `1.0.1-free` /
minSdk 26 / targetSdk 35, and the permission list has no `INTERNET`.

**Not tested here (no Android device or emulator is available in the build environment):**
real-device installation, app startup on hardware, launching Global/VNG Roblox, actual FastFlag
injection into Roblox, Shizuku/root commands (`wm size`, `su`, `am force-stop`), real resolution
switches, rendering after a switch, display-mode switching on hardware, and aspect-ratio
behaviour on different physical screens. The code paths are implemented and unit-tested where
possible, but they must be checked on a real ARM64 device with and without Shizuku/root.

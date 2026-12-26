# Notices and third-party components

## Masterstrap Android UI source

This repository is an independent fork of
[`Masterstrap/Masterstrap-Android`](https://github.com/Masterstrap/Masterstrap-Android).

- Upstream license: MIT License, Copyright (c) 2026 Masterstrap (see `LICENSE`).
- The upstream repository contains only a partial Android UI snapshot (Java files and flattened
  resources). It has no Gradle project, manifest, or core engine classes.
- This fork rebuilds the UI as a complete Android application. The MIT license text is kept
  unchanged in `LICENSE`; fork modifications are made by the Masterstrap Free contributors.
- The proprietary Masterstrap Windows application/engine is not part of this fork and is not
  used or redistributed. No upstream paywall, billing, or license-check code is included.

## Third-party libraries

| Component | License | Use |
| --- | --- | --- |
| AndroidX AppCompat (`androidx.appcompat:appcompat:1.7.0`) | Apache-2.0 | Activities, fragments, themes, widgets |
| Material Components (`com.google.android.material:material:1.12.0`) | Apache-2.0 | Dialogs and UI components |
| Shizuku API and provider (`dev.rikka.shizuku:api:13.1.5`, `provider:13.1.5`) by RikkaApps | Apache-2.0 | Optional privileged shell bridge (`wm size`, flag file write, force-stop) |

Test-only dependencies: JUnit 4.13.2 (EPL-1.0), Robolectric 4.14.1 (MIT), AndroidX Test Core 1.6.1
(Apache-2.0).

The Cloudflare version worker files (`src/index.js`, `test/index.test.js`, `package.json`,
`package-lock.json`, `wrangler.jsonc`, `version.json`) are kept from the upstream snapshot and
updated for this fork. They are not part of the Android APK.

## Roblox

This app is not affiliated with, endorsed by, or sponsored by Roblox Corporation. "Roblox" is a
trademark of Roblox Corporation. The app only starts an installed Roblox app and writes local
Android client settings when the user grants Shizuku or root access. No Roblox account, login,
authentication, payment, or license is bypassed.

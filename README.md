# autoSferes (اتواس فرس) — v1.2.2

Bilingual Persian / English Android starter for transparent, user-controlled message workflows.

## Build

- Requires JDK 17 (or a compatible newer JDK).
- Linux/macOS: `chmod +x gradlew` (if needed), then `./gradlew --no-daemon assembleDebug`.
- Windows: `gradlew.bat --no-daemon assembleDebug`.
- The included launcher bootstraps Gradle 8.9 when that exact version is not already installed. An internet connection is required for the first download and Android dependencies.
- Android Gradle Plugin is pinned to 8.7.3; use the included Gradle 8.9 launcher rather than a system Gradle 9.x installation.

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Features in this source

- Full rule management: create, edit, enable/disable, and delete keyword rules.
- Full destination management: create, edit, verify/unverify, and delete recipient entries.
- Room-backed persistence for rules and approved destinations.
- Rule and destination changes are written to the local activity audit log.
- Activity history reads from Room and supports clearing the log.

## Privacy and safety

This build intentionally does not request SMS-reading or SMS-sending permissions and does not silently monitor or forward private messages. Rules and destinations are locally managed records for a user-reviewed workflow. The destination screen does not contact saved phone numbers.


## v1.2.5 build fix
- Pin Compose Material3 to 1.3.1 and normalize the NavigationBarItem import used by the bottom navigation.


## v1.2.5 build fix
- Replaced the Material3 NavigationBarItem dependency with a native clickable Compose navigation item to avoid the unresolved reference in CI.


## Build notes (1.2.7)
- Replaced the unresolved Material 3 `NavigationBarItem` call with a native Compose navigation item.
- Removed `Modifier.weight` from the standalone navigation-item helper; it is not a `RowScope` receiver.
- CI installs Gradle 8.9 explicitly and performs a clean debug build.
- Room schema export is disabled until a schema output directory is configured.


## Changes in 1.2.7
- Dashboard counters are derived from locally stored rules, destinations, activity records, and pending-review records.
- Weekly day selection and start/end times are persisted on the device.
- Rule editor accepts comma-separated keywords and phrases.
- Battery settings button opens Android's app details settings.
- Banner visibility is read from the remote JSON configuration (keys supported: `banner_enabled`, `show_banner`, or `enabled`). If the config cannot be reached, the banner defaults to visible.
- The launcher icon uses a 3D app illustration.

The configured remote JSON URL is `https://raw.githubusercontent.com/shahabsystem/Timegoo/main/timegoo-config.json`; confirm that this exact file exists in the repository and uses one of the supported boolean keys. SMS reading/sending, hidden forwarding, and a background SMS receiver are not enabled in this build.

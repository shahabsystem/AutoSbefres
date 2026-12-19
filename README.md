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


## Build notes (1.2.6)
- Replaced the unresolved Material 3 `NavigationBarItem` call with a native Compose navigation item.
- Removed `Modifier.weight` from the standalone navigation-item helper; it is not a `RowScope` receiver.
- CI installs Gradle 8.9 explicitly and performs a clean debug build.
- Room schema export is disabled until a schema output directory is configured.


## Version 1.2.9 - SMS background monitoring
- Added user-consented RECEIVE_SMS runtime permission and SMS_RECEIVED receiver.
- Incoming messages are matched locally against comma-separated enabled rule keywords.
- Matches are recorded in local history as PENDING for manual review; no automatic forwarding or sending occurs.
- Added a user-enabled ongoing foreground status notification and boot-time restoration.
- Added Android 13+ notification permission request.


## Version 1.2.9 - SMS background monitoring
- Added user-consented RECEIVE_SMS runtime permission and SMS_RECEIVED receiver.
- Incoming messages are matched locally against comma-separated enabled rule keywords.
- Matches are recorded in local history as PENDING for manual review; no automatic forwarding or sending occurs.
- Added a user-enabled ongoing foreground status notification and boot-time restoration.
- Added Android 13+ notification permission request.

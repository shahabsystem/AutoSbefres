# autoSferes (اتواس فرس) — v1.2.1

Bilingual Persian / English Android starter for transparent, user-controlled message workflows.

## v1.2.1 changes
- Full rule management: create, edit, enable/disable, and delete keyword rules.
- Full destination management: create, edit, verify/unverify, and delete recipient entries.
- Room-backed persistence for rules and approved destinations.
- Rule and destination changes are written to the local activity audit log.
- Activity history reads from Room and supports clearing the log.
- No SMS interception, background reading, or automatic forwarding is implemented.

## Privacy and safety
This build intentionally does not request SMS-reading or SMS-sending permissions and does not silently monitor or forward private messages. Rules and destinations are locally managed records for a user-reviewed workflow. The destination screen does not contact saved phone numbers.

## Build
Run the GitHub Actions workflow `.github/workflows/build-apk.yml`.

Expected artifact:
`app/build/outputs/apk/debug/app-debug.apk`

- Kotlin
- Jetpack Compose
- Room 2.6.1
- minSdk 26
- compileSdk 35
- Application ID: `ir.hamed.autosferes`


### بنر تبلیغاتی نسخه 1.2.1

بنر پایین برنامه از فایل زیر بارگذاری می‌شود:
`https://raw.githubusercontent.com/shahabsystem/Timegoo/main/banner.html`
برای تغییر محتوای بنر، فایل `banner.html` را در مخزن Timegoo ویرایش کنید. فایل فعلی مخزن فقط ظرف تبلیغ و نمونه‌کدهای کامنت‌شده دارد؛ برای نمایش آگهی واقعی باید کد ارائه‌دهنده تبلیغات در آن قرار گیرد.


## Banner and settings
- The bottom banner uses the same raw HTML URL as Timegoo: `https://raw.githubusercontent.com/shahabsystem/Timegoo/main/banner.html`.
- The banner can be shown or hidden from Settings; this preference is saved on the device.
- Developer details and both support links are included in Settings.
- The current upstream `banner.html` contains an empty ad container and commented sample snippets only. A real ad will appear only after an ad provider's code is added to that upstream file.

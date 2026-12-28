# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

TIA LMS: native Android app (Kotlin 2.1, Jetpack Compose Material 3, OkHttp, single `:app` module) for students and teachers of Tertiary Infotech Academy, the Private Education Institution. Backend is the PEI's LMS at `https://www.tertiaryinfotech.edu.sg`, API root `/api/mobile/v1/`. iOS twin: `/Users/alfredang/projects/tertiary/mobile/iOS/tiapeiapp`.

## Identity (do not change)

- `applicationId` `com.tertiaryinfotech.tiapeiapp`; `namespace` and Kotlin package `com.tertiaryinfotech.tiapei` (they differ, so the launch component is `com.tertiaryinfotech.tiapeiapp/com.tertiaryinfotech.tiapei.MainActivity`).
- Published on the corporate Google Play account only. Version 1.0 (versionCode 1) was sent for review on the production track on 8 Dec 2026.

## Commands

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:testDebugUnitTest    # JVM unit tests
./gradlew :app:testDebugUnitTest --tests "com.tertiaryinfotech.tiapei.HelpersTest.timesUseTheTwelveHourClock"
./gradlew :app:lintDebug            # stock AGP lint; no lint config in the repo
./gradlew :app:bundleRelease        # release AAB, signed when keystore.properties exists
```

Tests: one JVM class, `app/src/test/java/com/tertiaryinfotech/tiapei/HelpersTest.kt` (module labels, Singapore-time date and time formatting, policy links). There are no instrumented tests (`app/src/androidTest` does not exist).

There is no release script in this repo. `scripts/make_icon.swift` only draws the icon: `swift scripts/make_icon.swift <out.png> [size=1024] [--foreground]` (`--foreground` renders the lettering alone for the Android adaptive icon).

## Architecture

All source is one flat package of nine files, `app/src/main/java/com/tertiaryinfotech/tiapei/`. Single activity, one state holder, no DI, no navigation library.

- `Site.kt`: site address, contact, time zone (`Asia/Singapore`), privacy and terms links. `baseUrl` is a `@Volatile var` so a debug build can point at another server; `apiUrl` and `portalUrl` derive from it.
- `Api.kt`: OkHttp JSON client with suspend `get` and `post`. Errors are `{"error":"<message>"}` and the text is shown to the user. Sends `Authorization: Bearer <token>`, `X-TIA-Role: <student|teacher>` and `User-Agent: TIALMS-Android/<version> (<applicationId>)`. A 401 on a non-`auth/` path signs the user out. IPv4 addresses are tried first. `TokenStore` keeps the token, chosen role and last user JSON in `EncryptedSharedPreferences`.
- `Models.kt`: API models parsed by hand from `org.json`, plus `Day` date and time formatting. `HelpersTest` covers `Day` and `moduleLabel` (in `Ui.kt`).
- `AppViewModel.kt`: session (`auth/send-code`, `auth/verify`, `me`), the Student or Teacher view, `epoch` (bumped when the view changes so screens reload), `openClassId`. Offline start keeps the token and adopts the stored user.
- `MainActivity.kt`: root, top bar and tabs. `SignInScreen.kt`: email-code sign-in. `Screens.kt` and `ClassScreen.kt`: Home, Calendar, Certificates, Account and the class page. `Ui.kt`: colours and shared composables.
- Certificates open in a Custom Tab (`androidx.browser`).
- Config: `local.properties` holds `sdk.dir`. `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) and `keystore/tialms-upload.jks` are gitignored; without them the release build is debug-signed. The only `BuildConfig` fields are the generated ones.

## Gotchas

- The only permission is `INTERNET`, and the README states the app has no analytics, advertising or tracking. Keep it that way unless asked.
- The release build is minified and resource-shrunk (R8). Models use no reflection, so `proguard-rules.pro` holds only `-dontwarn` lines.
- Cleartext HTTP is allowed in debug builds only (`app/src/debug/AndroidManifest.xml`), so the `base_url` extra can reach a local dev server.
- Debug builds only: intent extras for emulator checks and store screenshots, read in `MainActivity.onCreate`. Release builds ignore them.

  ```bash
  adb shell am start -n com.tertiaryinfotech.tiapeiapp/com.tertiaryinfotech.tiapei.MainActivity \
    --es base_url http://10.0.2.2:3099 --es token <token> --es role student --es tab calendar
  ```

  Also `--ez signed_out true`, `--es tab home|calendar|certificates|account`, `--ei class <id>`, `--ei class_tab 0..3`.
- Store text is in `store/short_description.txt` and `store/full_description.txt`, phone screenshots in `store/screenshots/phone/`, icon and feature graphic in `play-assets/`. Release notes come from `CHANGELOG.md`.
- Updates must be signed with the same upload key, which is not in git. The README says to keep a backup.
- `org.gradle.configuration-cache=true` is on in `gradle.properties`.

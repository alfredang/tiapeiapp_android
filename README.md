# TIA LMS (Android)

The learning app of Tertiary Infotech Academy, a Private Education Institution in Singapore, for its students and teachers. It talks to the academy's LMS at https://www.tertiaryinfotech.edu.sg (`/api/mobile/v1`).

- **Sign in** with a 6-digit code sent by email (no password). Accounts are created by the academy on enrolment.
- **Home**: this week's sessions and your classes, each with its progress across the course modules.
- **Class**: module timeline with assessment results, the full timetable with your attendance, notices and courseware; one tap to join the live class or the class WhatsApp group.
- **My Calendar**: every upcoming session, by month, tagged with its module (Singapore time).
- **Certificates** (students): one certificate per module and the final certificate, each opened as a page you can print or save as PDF.
- **Account**: switch between the Student and Teacher view when you hold both roles; sign out.

## Build

Kotlin, Jetpack Compose (Material 3), OkHttp. minSdk 26, targetSdk 36. The only permission is INTERNET.

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:bundleRelease        # release bundle; signed when keystore.properties exists
```

Application id `com.tertiaryinfotech.tiapeiapp`. Release signing reads `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), which is not committed; without it the release build is debug-signed.

## Layout

| File | What it holds |
|---|---|
| `Site.kt` | Site address, contact and time zone |
| `Api.kt` | JSON client; token in encrypted preferences |
| `Models.kt` | API models and date formatting |
| `AppViewModel.kt` | Session, view switch, loader |
| `MainActivity.kt` | Root, top bar and tabs |
| `SignInScreen.kt` | Email-code sign-in |
| `Screens.kt`, `ClassScreen.kt` | Home, Calendar, Certificates, Account and the class page |
| `Ui.kt` | Colours and shared composables |

## Debug hooks (debug builds only)

Intent extras for emulator checks and store screenshots; release builds ignore them.

```bash
adb shell am start -n com.tertiaryinfotech.tiapeiapp/com.tertiaryinfotech.tiapei.MainActivity \
  --es base_url http://10.0.2.2:3099 --es token <token> --es role student --es tab calendar
```

| Extra | Effect |
|---|---|
| `base_url` (string) | Use another server |
| `token`, `role` (string) | Sign in with a token as `student` or `teacher` |
| `signed_out` (boolean) | Start signed out |
| `tab` (string) | `home`, `calendar`, `certificates` or `account` |
| `class`, `class_tab` (int) | Open a class id on section 0 to 3 |

## Privacy

The app stores only the sign-in token and the chosen view, encrypted on the device. It has no analytics, advertising or tracking. Privacy policy: https://www.tertiaryinfotech.com/privacy · Terms: https://www.tertiaryinfotech.com/terms

© 2026 Tertiary Infotech Academy Pte Ltd

## Tests

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:testDebugUnitTest
```

## Release

Version 1.0 (versionCode 1) was sent for review on the Google Play production track on 8 Dec 2026, on the corporate developer account. Store text, screenshots and the feature graphic are in `store/` and `play-assets/`; release notes in `CHANGELOG.md`. The upload keystore (`keystore/`) and `keystore.properties` are not committed: keep a backup, since updates must be signed with the same upload key.

# Tinride

Android and iOS app (Kotlin Multiplatform, Compose Multiplatform) and a desktop admin app.

- Android: open the project in Android Studio and run `composeApp`, or `./gradlew :composeApp:installDebug`.
- iOS: open `iosApp/iosApp.xcodeproj` in Xcode, set your team in `iosApp/Configuration/Config.xcconfig`
  (`TEAM_ID`), and run.
- Admin desktop: `./gradlew :adminDesktop:run` (`-PadminBaseUrl=http://localhost:8080` for a local backend).

Debug builds and the admin desktop app talk to staging, `https://staging.tinride.com` (code 123456 logs in), release
builds to `https://api.tinride.com`. See CLAUDE.md for the architecture.

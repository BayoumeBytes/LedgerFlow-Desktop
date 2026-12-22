# LedgerFlow

This project is targeting Android, iOS, Desktop (fast UI development with Compose Hot Reload), built with
[Gradle](https://gradle.org/).

- [/androidApp](./androidApp) contains the Android application.
- [/desktopApp](./desktopApp) contains the desktop (JVM) application.
- [/iosApp](./iosApp) contains the iOS application.
- [/shared](./shared) holds the code shared across your applications — Compose UI,
  business logic, and platform-specific implementations. [src](./shared/src) is for common code; the
  sibling `src@<platform>` folders (for example `src@android`) hold code compiled only for the platform named in the
  folder.

The `gradlew` (macOS/Linux) and `gradlew.bat` (Windows) wrappers in the project root download the pinned Gradle
version on first use. JDK 25 is required. Build the whole project with `./gradlew build`.

### Running

- Android app: `./gradlew :androidApp:installDebug`
- Desktop app: `./gradlew :desktopApp:run` (or `:desktopApp:hotRun` for Compose Hot Reload)
- iOS app: open `iosApp/module.xcodeproj` in Xcode and run the `app` scheme

### Server connection

Business records are loaded from and saved to the configured API. The application requires an online
server session and does not provide offline records, local drafts, or an offline cache. Session cookies
are persisted securely by the platform; appearance preferences remain local to the device.

### Testing

Run the project's tests with `./gradlew allTests test`, or `./gradlew :shared:allTests` for the shared module.

---

Learn more
about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html), [Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/), [Kotlin/Wasm](https://kotl.in/wasm/), [Ktor](https://ktor.io/).

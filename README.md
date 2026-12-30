# Kanso

Kanso is a minimal Android launcher built with Jetpack Compose and Material You 3 Expressive design.

## Features
- **Dynamic color theming** (Android 12+)
- **Music widget** with notification listener integration
- **Icon pack support** with custom icon loading
- **Customizable clock** with variable font settings (weight, width, slant, grad, rond)
- **Honeycomb app grid** on home screen (up to 7 favorites)
- **Widget support** with drag-to-place and resize capabilities
- **App drawer** with search and alphabetical categorization
- **Real-time app updates** - automatically detects app installations/uninstalls
- **Haptic feedback** for interactions
- **Settings** for grid columns, icon size, labels, and more
- **Material You 3 Expressive** design language throughout

## Build and test

Use JDK 17 (including `javac`) and the Android SDK with platform **36**, Build Tools **35.0.0**, and Platform Tools. Set `ANDROID_HOME` to your own SDK directory, or let Android Studio create a local `local.properties`. Do not commit machine-specific paths.

From the repository root:

```sh
./gradlew testDebugUnitTest assembleDebug
```

On Windows use `gradlew.bat`. The wrapper fetches the pinned Gradle distribution on first use. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To install or run the instrumented tests, start an **Android 12 (API 31) or newer** emulator or connect a dedicated test device. Check `adb devices` first so only the intended test target is connected:

```sh
./gradlew installDebug
./gradlew connectedDebugAndroidTest
```

### Source layout

- `app/src/main/AndroidManifest.xml`: launcher declarations and permissions.
- `app/src/main/java/com/vanilletee/kanso/`: entry point, data and repositories in `data/`, screens, components, theme and view models in `ui/`, and helpers in `utils/`.
- `app/src/test/`: host-side unit tests; `app/src/androidTest/`: device-side instrumentation.
- `gradle/libs.versions.toml`: dependency versions; `gradle/wrapper/`: pinned build tooling.

## Permissions

- `QUERY_ALL_PACKAGES` lets the launcher enumerate installed apps.
- `REQUEST_DELETE_PACKAGES` allows requesting Android's uninstall dialog; it does not allow silent removal.
- Notification access for the music widget is optional.

## License
Apache-2.0

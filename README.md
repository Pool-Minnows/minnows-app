# minnows-app

The Minnows mobile app: record games, confirm results, and follow your rating.
Built with Compose Multiplatform, so one Kotlin codebase serves Android and iOS
(plus a desktop window for fast local development). Talks to
[minnows-api](https://github.com/Pool-Minnows/minnows-api).

## Layout

```
shared/      All app code: screens, state (AppViewModel), API client
androidApp/  Android launcher (MainActivity, manifest)
iosApp/      iOS launcher (SwiftUI wrapper, XcodeGen spec)
desktopApp/  Desktop window, phone-sized, for development
```

## Running

Start minnows-api locally first (see its README); it listens on port 8080.

| Platform | Command | Notes |
|---|---|---|
| Desktop | `./gradlew :desktopApp:run` | Quickest loop on Linux |
| Android | `./gradlew :androidApp:installDebug` | Emulator reaches the API at `10.0.2.2:8080` |
| iOS | `cd iosApp && xcodegen`, then run in Xcode | macOS only |
| Tests | `./gradlew :shared:jvmTest` | API client tests with a mock server |

Needs JDK 21. Android builds also need the Android SDK (`local.properties` with `sdk.dir=...`, or `ANDROID_HOME`).

## Sign-in

Until minnows-api has real login, the app signs in with a player id only
(the API's dev auth). Plain HTTP to a local API is allowed in Android debug
builds and on the iOS simulator only.

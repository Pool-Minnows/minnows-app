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

## Logo and icons

The logo (a pool ball with a minnow in its number circle) is defined once, in
`branding/generate_icons.py`. It writes the Android adaptive icon, the iOS
AppIcon, `branding/logo.svg` and the Compose `MinnowsLogo` / `MinnowsAppIcon`
vectors. Change the shapes or colours there and re-run it:

    python3 branding/generate_icons.py

Rendering the iOS PNG needs librsvg's Python bindings (`python3-gi`, `gir1.2-rsvg-2.0`)
and ImageMagick.

## iPhone (without a Mac)

GitHub Actions builds an unsigned `Minnows.ipa` on a hosted Mac
(`.github/workflows/ios.yml`). It runs on pushes to `main` and `sessions` that touch
the app, or by hand from the Actions tab (**iOS build → Run workflow**, which needs the
workflow on `main`). Download **Minnows-ipa** from the run's Artifacts and unzip it.

Install it from a Windows PC with [Sideloadly](https://sideloadly.io):

1. Install Apple's iTunes from apple.com (not the Microsoft Store), which brings the
   USB drivers; then install Sideloadly.
2. Plug in the iPhone, unlock it, and tap **Trust** on the phone.
3. In Sideloadly pick the iPhone, drag in `Minnows.ipa`, enter your Apple ID, Start.
   A free Apple ID works; Sideloadly signs the app with it.
4. On the iPhone: Settings → General → VPN & Device Management → trust your Apple ID.
5. Settings → Privacy & Security → **Developer Mode** → on (the phone restarts).

With a free Apple ID the app stops opening after 7 days; re-run step 3 to refresh it.

The app needs to reach the API: on the same Wi-Fi as the PC running `./gradlew runDev`,
enter `http://<that PC's LAN IP>:8080` as the server, and allow local network access
when iOS asks.

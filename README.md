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

The app talks to one server, built in as `SERVER_URL` in `shared/.../Platform.kt`:
`https://minnows-api.brgdev.xyz`, the API running on talos, public through a Cloudflare Tunnel.
No VPN or Tailscale is needed.

| Platform | Command | Notes |
|---|---|---|
| Desktop | `./gradlew :desktopApp:run` | Quickest loop on Linux. `MINNOWS_SERVER=http://localhost:8080` uses a local `./gradlew runDev` instead |
| Android | `./gradlew :androidApp:installDebug` | |
| iOS | `cd iosApp && xcodegen`, then run in Xcode | macOS only |
| Tests | `./gradlew :shared:jvmTest` | API client tests with a mock server |

Needs JDK 21. Android builds also need the Android SDK (`local.properties` with `sdk.dir=...`, or `ANDROID_HOME`).

## Accounts

Players create an account with a username (their player id) and password, or log in.
The server returns a login token, which the app keeps (in the Keychain on iOS, app-private
storage on Android and desktop) so you stay logged in. Settings (the gear, top right)
changes the display name, email and password and logs out. An email (optional, at sign-up
or in Settings) lets you reset a forgotten password: "Forgot password?" emails a 6-digit code.

## Screens and live updates

Three tabs: **Profile** (your rating, results to confirm, sessions), **Play** (record games
by swiping) and **Rankings**. While the app is on screen it holds the server's live-updates
stream (`GET /events`), so a game reported against you, a confirmation or a rating change
shows up without refreshing. Profile and Rankings also have pull to refresh; Rankings shows
"Live" while connected. The connection is dropped when the app goes to the background and
reopened, with a full refresh, when it comes back.

**One game at a time.** The server holds at most one unconfirmed game between two players.
After you swipe, Play shows "Waiting for …" until your opponent confirms or disputes it; if
they reported first, their report takes the place of the swipe card, with Confirm and
Dispute. Reports waiting on you also appear at the top of every tab. The scoreboard on Play
is the server's current session with that opponent (confirmed games within the last hour).

## CI

Every pull request runs `CI / test` (shared tests, Android and desktop builds, iOS Kotlin
compile) and `iOS build / ipa`. Both must pass to merge to `main`.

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
(`.github/workflows/ios.yml`). It runs on every pull request and on `main`, or by hand
from the Actions tab (**iOS build → Run workflow**). Download **Minnows-ipa** from the
run's Artifacts and unzip it.

Install it from Linux with [Impactor](https://github.com/claration/impactor) (an AppImage):

1. Plug in the iPhone with a data cable (not charge-only), unlock it, and tap **Trust**.
   `usbmuxd` must be running (`systemctl status usbmuxd`).
2. Start Impactor, sign in with your Apple ID (a free one works), pick the iPhone and
   install `Minnows.ipa`. Impactor registers the device and signs the app.
3. On the iPhone: Settings → General → VPN & Device Management → trust your Apple ID.
4. Settings → Privacy & Security → **Developer Mode** → on (the phone restarts).

With a free Apple ID the app stops opening after 7 days; install it again to refresh it.

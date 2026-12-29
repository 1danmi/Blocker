# Blocker

A personal Android app that blocks websites in Chrome. When you open a site on your
list, an accessibility service changes Chrome's address bar to
`http://127.0.0.1:8080/blocked?t=<one-time code>`, a page that the app serves itself.

## Install
1. Copy `Blocker-debug.apk` to the phone and open it. Allow "Install unknown apps" for the
   app you open it with.
2. Open Blocker and tap **Open accessibility settings** (Installed apps → Blocker → On → Allow).
3. On Android 13 and later, if Blocker is greyed out in Accessibility settings: open
   Settings → Apps → Blocker → ⋮ → **Allow restricted settings**, then try again.

## Build
Needs JDK 17+ and the Android SDK (platform 35). Run `gradle assembleDebug`
(or open the folder in Android Studio). Unit tests: `gradle testDebugUnitTest`.

## Files
- `BlockerService.kt` – watches Chrome's address bar and redirects.
- `LocalServer.kt` – serves the redirect page on 127.0.0.1:8080 (size and time limits, 4 workers, Host check, security headers).
- `HttpRequest.kt`, `BlockTokens.kt` – bounded request reader and one-time redirect codes (unit tested).
- `Domains.kt` – domain clean-up and subdomain matching (unit tested).
- `Store.kt` – blocklist, on/off switch, daily counts (SharedPreferences).
- `MainScreen.kt`, `SetupScreen.kt` – the app screens.
- `assets/blocked.html` – the redirect page.

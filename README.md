# سفره‌چی — Android app for Cafe Bazaar

The app is the web code in `web/` (the same files as the Claude artifact), wrapped in a small Kotlin WebView app with Cafe Bazaar subscriptions (Poolakey).

## How a build happens
Every push to `main` (or **Actions → Build APK → Run workflow**) builds two files, found under the run's **Artifacts**:

| File | What it is |
|---|---|
| `sofrechi-1.0.N-cafebazaar.apk` | Signed release. This is the one you upload to Cafe Bazaar. |
| `sofrechi-1.0.N-test.apk` | Test copy (`com.sofrechi.app.debug`), installs next to the real one. |

The version code goes up by one on every build, as Cafe Bazaar requires.

## Settings (Settings → Secrets and variables → Actions)
| Name | Kind | What |
|---|---|---|
| `SOFREH_KEYSTORE_BASE64`, `SOFREH_KEYSTORE_PASSWORD`, `SOFREH_KEY_ALIAS`, `SOFREH_KEY_PASSWORD` | secrets | Signing key. **Keep your own backup of the .jks file and passwords: without them you can never update the app on Cafe Bazaar.** |
| `BAZAAR_RSA` | secret | Cafe Bazaar developer panel → your app → In-app payments → RSA key. Until it is set, purchases are not signature-checked. |
| `PRICES_URL` | variable | Full URL of a `prices.json` hosted somewhere reachable inside Iran. Empty = the prices bundled in the app. |
| `AI_URL` | variable | Assistant server in Iran. Empty = the assistant is hidden. |

## Subscriptions to create in the Cafe Bazaar panel
Exactly these product ids (they are in `web/index.html`, `PIDS`):
- `sofre_yearly` — سالانه, 1,299,000 toman
- `sofre_monthly` — ماهانه, 299,000 toman

## Changing the app
Edit files in `web/`, push, and download the new APK. `tools/prepare_web.py` copies `web/` into the app (leaving `admin.html` out) and `tools/fetch_fonts.py` bundles the Vazirmatn font.

To build on your own computer instead: open the folder in Android Studio, run `python3 tools/fetch_fonts.py && python3 tools/prepare_web.py` once, then Build → Build APK.

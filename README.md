# IC Card Wallet

An Android app built with Kotlin and Jetpack Compose (styled after Samsung One UI) to scan Japanese transit IC cards over NFC FeliCa, inspect balances and recent transaction history, save cards locally, display balances on a customizable home screen widget, and stay up to date via GitHub Releases.

## Supported Cards

- **JR East**: Suica, Welcome Suica
- **Tokyo / Kanto Private Rail**: PASMO
- **JR West**: ICOCA
- **JR Central / Nagoya**: TOICA, manaca
- **JR Hokkaido**: Kitaca
- **JR Kyushu / Fukuoka**: SUGOCA, nimoca, Hayakaken

## Key Features

- **NFC FeliCa Scanning (`NfcF`)**: Polls System Code `0x0003` (Cybernet) and reads Service `0x090F` (up to 20 recent history entries) with fallback to Service `0x008B` attribute balance. Multi-system cards (Mobile Suica, credit-linked IC cards) are supported by using the polled IDm.
- **Suica vs PASMO Disambiguation**: Because Suica and PASMO share Kanto region codes (`0`), scanning an unsaved Kanto card asks whether it is a Suica or PASMO card before saving.
- **Persistent Saved Cards**: Saves scanned cards locally to atomic JSON storage with custom nicknames, selectable card brand themes, and merged/deduplicated transaction history across re-scans.
- **Customizable Rescan Reminders**: Periodic WorkManager reminders (`6h`, `12h`, `Daily`, `2d`, `3d`, `Weekly`, or custom `1–168h`) so you remember to tap your card before its 20-entry ring buffer rolls over.
- **GitHub Releases OTA Updates**: Checks GitHub Releases on app launch (and manually in **Settings**) and lets you open the latest signed APK download in your browser or ignore an update version.
- **Home Screen Widget**: Displays your selected card's balance and last-scanned timestamp right on the home screen, with a live-preview One UI configuration screen to choose the card, toggle brand color vs One UI surface style, and adjust background opacity (`15%–100%`).
- **Samsung One UI & Foldable Design**: Collapsing headers, `26.dp` grouped blocks on `#F6F6F8` light / true `#000000` AMOLED dark canvases, One UI Blue (`#0381FE` / `#3E91FF`) accents, stylized emerald transit launcher icon, and a two-pane master-detail layout on foldables & tablets (automatically showing single-card details by default).
- **Demo Scan Mode**: Generates authentic 16-byte FeliCa blocks for preset cards (Suica, PASMO, ICOCA, Welcome Suica, plus an ambiguous Kanto IC card) and simulated trips for testing without physical NFC hardware.

## Building

Requires Android SDK (API 36) and JDK 17+.

### Run Unit Tests & Debug Build

```bash
./gradlew testDebugUnitTest assembleDebug
```

### Signed Release APK & App Bundle

Create a `keystore.properties` file in the project root (excluded from Git):

```properties
storeFile=keystore/release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

Then build the R8-minified APK and AAB:

```bash
./gradlew assembleRelease bundleRelease
```

Outputs are generated at:
- `app/build/outputs/apk/release/ICCardWallet-v1.3.1-release.apk`
- `app/build/outputs/bundle/release/ICCardWallet-v1.3.1-release.aab`

## Privacy

- Privacy policy: [PRIVACY.md](PRIVACY.md) (local-only card storage, no ads or tracking; network access is used solely for GitHub Releases update checks).

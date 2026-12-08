# IC Card Wallet

An Android app built with Kotlin and Jetpack Compose (styled after Samsung One UI) to scan Japanese transit IC cards over NFC FeliCa, inspect balances and recent transaction history, save cards locally, display balances on a customizable home screen widget, and receive bank-style transaction alerts and rescan reminders.

## Supported Cards

- **JR East**: Suica, Welcome Suica
- **Tokyo / Kanto Private Rail**: PASMO
- **JR West**: ICOCA
- **JR Central / Nagoya**: TOICA, manaca
- **JR Hokkaido**: Kitaca
- **JR Kyushu / Fukuoka**: SUGOCA, nimoca, Hayakaken

## Key Features

- **NFC FeliCa Scanning (`NfcF`)**: Polls System Code `0x0003` (Cybernet) and reads Service `0x090F` (up to 20 recent history entries) with fallback to Service `0x008B` attribute balance. Multi-system cards (Mobile Suica, credit-linked IC cards) are supported by using the polled IDm.
- **Persistent Saved Cards**: Saves scanned cards locally to atomic JSON storage with custom nicknames, selectable card brand themes, and merged/deduplicated transaction history across re-scans.
- **Bank-Style Scan Alerts & Low-Balance Warnings**:
  - Physical Japanese IC cards store balance and trip history offline on the FeliCa chip itself, so alerts trigger whenever you tap the card to your phone.
  - Compares each scan against the saved snapshot to post notifications for every newly detected charge or top-up (e.g., `Tokyo Suica • -¥210 — Train Fare · Tokyo -> Shinjuku • Balance ¥2,630`), grouped with an `InboxStyle` summary when multiple entries are detected.
  - Configurable low-balance threshold (`¥300`, `¥500`, `¥1,000`, `¥2,000`) and auto-update toggle in **Alerts & scanning**.
- **Customizable Rescan Reminders**: Periodic WorkManager reminders (`6h`, `12h`, `Daily`, `2d`, `3d`, `Weekly`, or custom `1–168h`) so you remember to tap your card before its 20-entry ring buffer rolls over.
- **Home Screen Widget**: Displays your selected card's balance and last-scanned timestamp right on the home screen, with a live-preview One UI configuration screen to choose the card, toggle brand color vs One UI surface style, and adjust background opacity (`15%–100%`).
- **Samsung One UI & Foldable Design**: Collapsing headers, `26.dp` grouped blocks on `#F6F6F8` light / true `#000000` AMOLED dark canvases, One UI Blue (`#0381FE` / `#3E91FF`) accents, stylized Suica adaptive launcher icon, and a two-pane master-detail layout on foldables & tablets (automatically showing single-card details by default).
- **Demo Scan Mode**: Generates authentic 16-byte FeliCa blocks for preset cards (Suica, PASMO, ICOCA, Welcome Suica) plus simulated trips so you can test scanning, history merging, and notifications without physical NFC hardware.

## Building

Requires Android SDK (API 37) and JDK 17+.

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
- `app/build/outputs/apk/release/ICCardWallet-v1.2.0-release.apk`
- `app/build/outputs/bundle/release/ICCardWallet-v1.2.0-release.aab`

## Privacy & Store Listing

- Privacy policy: [PRIVACY.md](PRIVACY.md) (100% offline, no `INTERNET` permission, no data collection).
- Google Play Console checklist & graphics: [play-store/LISTING.md](play-store/LISTING.md)

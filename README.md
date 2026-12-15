# IC Card Wallet

An Android app built with Kotlin and Jetpack Compose (styled after Samsung One UI) to scan Japanese transit IC cards over NFC FeliCa, inspect balances and recent transaction history, save cards locally, and display balances on a customizable home screen widget.

## Download

Grab the latest signed APK from [GitHub Releases](https://github.com/InnerKobold/ic-card-wallet/releases/latest) (`ICCardWallet-v1.3.1-release.apk`).

## Screenshots

<p align="center">
  <img src="screenshots/main-card.png" alt="Loaded Suica card showing balance and recent transactions" width="280" />
  &nbsp;&nbsp;
  <img src="screenshots/homescreen-widget.png" alt="Home screen with active IC Card Wallet balance widget" width="280" />
</p>

<p align="center">
  <img src="screenshots/foldable-two-pane.png" alt="Foldable inner display two-column master-detail layout" width="600" />
</p>

## Supported Cards

- **JR East**: Suica, Welcome Suica
- **Tokyo / Kanto Private Rail**: PASMO
- **JR West**: ICOCA
- **JR Central / Nagoya**: TOICA, manaca
- **JR Hokkaido**: Kitaca
- **JR Kyushu / Fukuoka**: SUGOCA, nimoca, Hayakaken

## Features

- **NFC FeliCa Scanning (`NfcF`)**: Polls System Code `0x0003` (Cybernet) and reads Service `0x090F` (up to 20 recent history entries) with fallback to Service `0x008B` attribute balance. Multi-system cards (Mobile Suica, credit-linked IC cards) are supported by using the polled IDm.
- **Suica vs PASMO Disambiguation**: Because Suica and PASMO share Kanto region codes (`0`), scanning an unsaved Kanto card asks whether it is a Suica or PASMO card before saving.
- **Local Card Storage**: Saves scanned cards on-device to atomic JSON storage with custom nicknames, selectable card brand themes, and merged/deduplicated transaction history across re-scans.
- **Home Screen Widget**: Displays your selected card's balance and last-scanned timestamp on your home screen, with options to choose the card, toggle brand color vs One UI surface style, and adjust background opacity (`15%–100%`).
- **Customizable Rescan Reminders**: Optional periodic WorkManager reminders (`6h`, `12h`, `Daily`, `2d`, `3d`, `Weekly`, or custom `1–168h`) so you remember to tap your card before its 20-entry ring buffer rolls over.
- **Samsung One UI & Foldable Design**: Collapsing headers, grouped cards on `#F6F6F8` light / `#000000` AMOLED dark canvases, and a two-pane master-detail layout on foldables & tablets (automatically showing single-card details by default).
- **Update Checks**: Checks GitHub Releases on launch (and manually in **Settings**) and opens the latest signed APK link in your browser when a newer release is available.
- **Demo Scan Mode**: Generates authentic 16-byte FeliCa blocks for preset cards and simulated trips for testing without physical NFC hardware.

## Building from Source

Requires Android SDK (API 36) and JDK 17+.

```bash
./gradlew testDebugUnitTest assembleDebug
```

To build a signed release APK, create a `keystore.properties` file in the project root (excluded from Git):

```properties
storeFile=keystore/release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

Then run:

```bash
./gradlew assembleRelease
```

The signed APK is output to `app/build/outputs/apk/release/ICCardWallet-v1.3.1-release.apk`.

## Privacy & Disclaimer

- Privacy policy: [PRIVACY.md](PRIVACY.md) (local-only card storage, no ads or tracking; network access is used solely to check GitHub Releases for newer versions).
- Independent IC card reader — not affiliated with or endorsed by JR East (Suica), PASMO Co., Ltd. (PASMO), JR West (ICOCA), or any other transit operator.

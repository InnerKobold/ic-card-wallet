# Google Play Store Listing & Submission Guide

## 1. Store Listing Copy

- **App Name** (30 chars max):  
  `IC Card Wallet`
- **Short Description** (78 / 80 chars):  
  `Scan Suica, PASMO & ICOCA NFC cards, track balances, trips & home widgets.`
- **Full Description**:
  ```text
  IC Card Wallet lets you check the balance and recent trip history of Japanese transit IC cards using your phone's NFC reader—no internet connection or account required.

  SUPPORTED TRANSIT IC CARDS
  • Suica & Welcome Suica (JR East)
  • PASMO (Tokyo / Kanto Private Rail)
  • ICOCA (JR West)
  • TOICA & manaca (Chubu / Nagoya)
  • Kitaca (JR Hokkaido)
  • SUGOCA, nimoca & Hayakaken (Kyushu)

  KEY FEATURES
  • Instant NFC FeliCa Balance & History: Hold your IC card against the back of your phone to view your ¥ balance and up to 20 recent rides, bus fares, vending machine purchases, and top-ups.
  • Save & Organize Cards: Keep your cards saved in the app with custom nicknames and brand colors. Re-scanning automatically merges new transactions without losing older entries.
  • Bank-Style Activity Alerts: Whenever you tap a saved card to your phone, get a notification showing each newly detected charge or top-up plus optional low-balance warnings.
  • Custom Rescan Reminders: Schedule local reminders (every 6 hours up to weekly) so your saved history stays up to date.
  • Home Screen Balance Widget: Pin any saved card's balance and last-scanned time to your home screen with adjustable background opacity and brand color styling.
  • Optimized for Phones & Foldables: Clean One UI-inspired light and AMOLED dark modes, plus a two-pane split layout on unfolded foldables and tablets.
  • Built-In Demo Mode: Test scanning, history merging, and notifications anytime—even on devices without NFC.

  PRIVACY & DISCLAIMER
  100% offline. No internet permission, no ads, no analytics, and no data leaves your device.
  Unofficial balance viewer—not affiliated with or endorsed by JR East, PASMO Co., JR West, or any transit operator.
  ```

---

## 2. Play Console Declarations

- **Package / Application ID**: `com.innerkobold.iccardwallet`
- **Privacy Policy URL**: `https://raw.githubusercontent.com/InnerKobold/ic-card-wallet/main/PRIVACY.md` *(or enable GitHub Pages on `ic-card-wallet` and use `https://innerkobold.github.io/ic-card-wallet/PRIVACY`)*
- **Data Safety**:
  - Does your app collect or share any of the required user data types? **No** (app has zero network permissions and stores everything locally on device).
- **Ads**: **No, my app does not contain ads.**
- **Financial Features**: Select **My app doesn't provide any financial features** (it is an offline read-only NFC card viewer, not a payment/banking/lending service).
- **App Access (Instructions for Play Reviewers)**:
  > This app reads physical Japanese FeliCa NFC transit cards (`NfcF`). Because reviewers may not have a physical Suica/PASMO/ICOCA card on hand, tap **Scan IC card** (or **Try demo Suica**) and select any card under **Simulator / Demo scan** (`Suica`, `PASMO`, `ICOCA`, `Welcome Suica`) to test full scanning, saving, card details, **Simulate trip** transaction alerts, and **Alerts & scanning** settings.

---

## 3. Files to Upload to Play Console

1. **App Bundle**: `app/build/outputs/bundle/release/ICCardWallet-v1.2.0-release.aab`
2. **Deobfuscation (R8) Mapping File**: `app/build/outputs/mapping/release/mapping.txt`
3. **App Icon (`512 × 512`)**: `play-store/icon-512.png`
4. **Feature Graphic (`1024 × 500`)**: `play-store/feature-graphic-1024x500.png`
5. **Screenshots**: Capture at least 2 phone screenshots (and optional foldable/tablet screenshots for large-screen featuring).

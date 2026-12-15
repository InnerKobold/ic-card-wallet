# Privacy Policy — IC Card Wallet

**Effective Date:** December 15, 2026  
**Package ID:** `com.innerkobold.iccardwallet`

IC Card Wallet is a privacy-first utility app for reading Japanese transit IC cards over NFC FeliCa.

## 1. No Personal Data Collection or Sharing
- IC Card Wallet **does not collect, transmit, sell, or share** any personal data, card identifiers (`IDm`), balances, or transaction histories.
- The app contains **no analytics, crash trackers, user accounts, or advertising SDKs**.

## 2. On-Device Storage Only
- When you scan a card and choose to save it, its card identifier (`IDm`), nickname, selected brand theme, balance, and recent history blocks are stored **strictly on your device** in local app storage (`saved_ic_cards.json` and local `SharedPreferences`).
- Cloud backup for `saved_ic_cards.json` is explicitly disabled in `backup_rules.xml` and `data_extraction_rules.xml`.
- Deleting a card in the app or uninstalling the app permanently removes its saved data from your device.

## 3. Permissions & Network Usage
- **NFC (`android.permission.NFC`)**: Used solely while the app is open or a card is tapped to read public unencrypted FeliCa balance and history blocks (System Code `0x0003`, Service `0x090F` / `0x008B`).
- **Notifications (`android.permission.POST_NOTIFICATIONS`, optional)**: Used only if enabled by you for periodic on-device reminders to rescan your IC card.
- **Internet (`android.permission.INTERNET`) & App Installs (`android.permission.REQUEST_INSTALL_PACKAGES`)**: Used exclusively to check GitHub Releases (`api.github.com/repos/InnerKobold/ic-card-wallet/releases/latest`) for newer app versions and, if you choose to download an update, fetch and install the signed release APK. No card or device data is transmitted.

## 4. Independent Application Disclaimer
IC Card Wallet is an independent, unofficial IC card reader and is not affiliated with, sponsored by, or endorsed by JR East (Suica), PASMO Co., Ltd. (PASMO), JR West (ICOCA), JR Central (TOICA), JR Hokkaido (Kitaca), JR Kyushu (SUGOCA), or any other transit operator.

## 5. Contact
If you have any questions about this Privacy Policy, please open an issue at:  
https://github.com/InnerKobold/ic-card-wallet/issues

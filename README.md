# FW Fuel Tracker

Offline-first Android alpha, Falcon Blue with the supplied orange FW Fuel Tracking product icon. The launcher and header use a square, reduced-size crop of the original raster artwork from the owner’s ChatGPT library; the original remains unchanged. Build with JDK 17, Android SDK 35 and Gradle 8.9: `gradle :app:assembleDebug`.

Features: multiple vehicles, independent fuel/AdBlue logs, odometer, optional GPS, costs, full-to-full consumption, editing, JSON backup and CSV export. No personal records in this repository. Import the private Drive-derived backup separately. Historical economy is labelled as imported; unknown fills do not enter new measured full-to-full calculations.

## Automatic updates and signing
The app checks the official GitHub latest release on launch, at most daily after a successful check, and manually in Garage. It compares the version code embedded in the signed APK asset filename. Newer releases prompt the user to download and approve installation in Android. No fuel data is transmitted. No unattended install or background polling.

Before distributing the first production APK, configure repository Actions secrets FW_KEYSTORE_BASE64, FW_KEYSTORE_PASSWORD, FW_KEY_ALIAS and FW_KEY_PASSWORD using the permanent FW signing key (never commit it). GitHub Actions builds a debug artifact on each push. The Publish signed FW Fuel workflow verifies signing and publishes a signed versioned APK when manually dispatched or when .github/release-request.txt changes. Bump versionCode and versionName and update the request as vVERSION:CODE for each release. Debug APK signatures may differ across runners and cannot be upgraded to differently signed release APKs; export/import data if switching.

## FW app baseline for future projects
Include automatic version checks and manual check control, consistent package ID and permanent signing, a versioned signed release pipeline, offline functionality where possible, private backups and import/export from the first build. Never commit personal user data or signing secrets.

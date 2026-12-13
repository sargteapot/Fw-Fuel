# FW Fuel Tracker

Offline-first Android alpha, Falcon Blue with the supplied orange FW Fuel Tracking product icon. The launcher and header use a square, reduced-size crop of the original raster artwork from the owner’s ChatGPT library; the original remains unchanged. Build with JDK 17, Android SDK 35 and Gradle 8.9: `gradle :app:assembleDebug`.

Features: multiple vehicles, independent fuel/AdBlue logs, odometer, optional GPS, costs, full-to-full consumption, editing, JSON backup and CSV export. No personal records in this repository. Import the private Drive-derived backup separately. Historical economy is labelled as imported; unknown fills do not enter new measured full-to-full calculations.

## Automatic updates and signing
The app checks the official GitHub latest release on launch, at most daily after a successful check, and manually in Garage. It compares the version code embedded in the signed APK asset filename. Newer releases are downloaded internally, verified by SHA-256, package, version and signing certificate, then presented for Android installation. No fuel data is transmitted. No unattended install or background polling.

Before distributing the first production APK, configure repository Actions secrets FW_KEYSTORE_BASE64, FW_KEYSTORE_PASSWORD, FW_KEY_ALIAS and FW_KEY_PASSWORD using the permanent FW signing key (never commit it). GitHub Actions builds a debug artifact on each push. The Publish signed FW Fuel workflow verifies signing and publishes a signed versioned APK when manually dispatched or when .github/release-request.txt changes. Bump versionCode and versionName and update the request as vVERSION:CODE for each release. Debug APK signatures may differ across runners and cannot be upgraded to differently signed release APKs; export/import data if switching.

## FW app baseline for future projects
Include automatic version checks and manual check control, consistent package ID and permanent signing, a versioned signed release pipeline, offline functionality where possible, private backups and import/export from the first build. Never commit personal user data or signing secrets.

## v0.4-alpha
Combined fuel and AdBlue visits share date, location, odometer and notes; fluid amounts, prices, tank states and record IDs remain independent. AdBlue can be enabled or disabled per vehicle; existing AdBlue history is preserved when disabled. Older backups migrate with AdBlue enabled if that vehicle already has AdBlue entries, otherwise disabled. Dashboard displays separately labelled historical economy, distance and interval cost estimates when measured full-to-full results are unavailable. Historical records are not silently assumed to be full fills. Import replaces matching IDs only with user approval. Tested JavaScript syntax, old-record migration and simulated submissions for each fluid combination; real-device testing is pending.

## v0.5-alpha
Native updater adapted from FW Sales Tracker; trusted HTTPS redirect allowlist, alpha release channel, checksum and package/version/certificate checks, explicit install permission, nonexported cache-only FileProvider, atomic private pre-update recovery export, and automatic check opt-out. Previous app versions still open the browser for this one transitional update. Since last fuel shows local calendar days, date, amount and distance only when a newer odometer reading exists. No live odometer inference. Real-device update QA pending.

## v0.6-alpha
Remove distance since last fuel from the dashboard: no live vehicle tracking. Keep elapsed calendar days, last fill date, amount and location. Existing odometer history and recorded distances remain unchanged.

## v0.7-alpha
GPS moved to top of new fill; automatic foreground-only fix when already permitted. Accurate named stops are remembered locally (within 100 m, max reported uncertainty 75 m; ambiguity rejected), shared across vehicles, included in JSON backups. Manual text is not overwritten. New fills default to full, existing statuses unchanged. Partial fill gauge optionally records estimated post-fill percentage, independent of volume/economy. CSV includes level and GPS accuracy. Imported high-precision prices remain editable. Simulated matching and migration tested; physical-device GPS and UI tests pending.

## v0.8-alpha
Optional per-vehicle combined fuel tank capacity in litres. Gauge design unchanged; recorded post-fill percentage can show estimated litres and available tank space. Dashboard includes theoretical range immediately after last fill based on recorded economy, not current range or live fuel level. Full-to-full economy unchanged. Missing capacity and unknown levels stay unknown; JSON persists capacity and CSV exports it. Simulated capacity, migration, and gauge preservation checks passed; device QA pending.

## v0.9-alpha
Tank-balance consumption: previous recorded post-fill contents + all intervening fuel purchases − ending recorded contents. Uses odometer distance and capacity; weighted nonoverlapping interval average, clearly labelled estimated where a partial gauge endpoint is used. Existing full-to-full statistics remain independent. Reject negative/nonpositive balances, implausible ending fill and capacity changes; no inferred live fuel. Capacity saved per new fuel entry, older entries fall back to configured capacity. History and CSV show interval results. Simulated tests for partial, full, missing gauge readings, and invalid balances passed. Device QA pending.

## v0.10-alpha
Optional independent pump number for fuel and AdBlue, visible in history and included in JSON/CSV. Older records migrate to empty pump values. No private fleet records in the repository. Tested schema migration and separate pump fields; device QA pending.

## v0.11-alpha
Separate optional AdBlue tank capacity visible when AdBlue is enabled, preserved when disabled. AdBlue gauge estimates litres/space, independent tank-balance consumption, history and CSV; no diesel capacity applied to AdBlue. Existing entries without capacity use the configured AdBlue capacity; full-to-full remains independent. No assumed capacity. Simulated migration and consumption tests passed; device QA pending.

## v0.12-alpha
Per-vehicle Odo only, Hubo only, or both; choose which source drives all full-to-full, tank balance, AdBlue, and interval CSV calculations. Missing source never substituted from the other meter. Both readings stored independently; paired distance variance shown on overview. Legacy transport workbook import notes with explicit Hubodometer values migrate into structured readings automatically, enabling both by default while keeping Odo as calculation source. Other vehicles default to Odo. Historical imported Odo estimates are not used when Hubo selected. Existing settings/history preserved. Simulated migration and independent distance tests passed; device QA pending.

## v0.13-alpha
Garage → Stats settings: independent per-vehicle overview switches for all metric tiles and recent activity, show/hide all. Empty sections are hidden, add-fill remains available. Preferences persist in JSON backups and vehicle edits; old backups default to all on. Average km/day uses selected Odo/Hubo difference divided by elapsed local calendar days between first and latest valid readings, including non-driving days; same-day/insufficient readings and decreasing counters yield no result. No data deletion. Simulated calculation and visibility tests passed; device QA pending.

## v0.26-alpha — FW Spend link
Read-only local provider for permanently signed FW Spend. Lists vehicle identities/labels and returns only requested vehicles' fill IDs, date, paid cents, fuel kind, quantity and station. No GPS, payment-card labels, notes, or write access. Spend independently selects personal vehicles; no automatic inclusion of work vehicles. Unknown or zero paid costs are excluded by Spend. Device inter-app security and import tests pending.

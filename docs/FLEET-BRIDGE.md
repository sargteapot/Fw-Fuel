# Local FW Fleet profile bridge
0.14-alpha adds read-only ContentProvider, exact Fleet package, calling UID and current permanent signer pin; no writes, no fuel history, locations, notes, cloud or shared storage. Returns only source ID, name, registration, fleet number, configured distance source, latest valid chronological reading (rounded whole km; -1 if unknown). Never changes Fuel preferences. Fleet must independently verify Fuel certificate and ask consent. Fuel's existing permanent signer is checked by release CI. Device cross-app tests pending.

First release workflow compiled/tested successfully and apksigner reported expected certificate but the check expected a legacy output label. Updated parser accepts both labels, still requires exact expected unique certificate digest and successful verification. Retrying same unpublished version. No secret changes.

0.15-alpha: v2 projection independently selects latest chronological valid odometer and hubodometer (unknown -1), retains selected economy source metadata. v1 maintained for compatibility only. Fleet should use v2 and never treat hubodometer as odometer. Same mutual trust; no extra data or writes. Tests expanded, release pending.

0.16-alpha: saved named payment profiles with per-litre discounts, per-fill card/discount snapshot, optional pump gross total, actual paid override, live estimate, net costs in stats, CSV fields and backward-compatible JSON profile merge. No card numbers or PINs; card selection manual, no NFC/payment integration. Test release pending.

0.17-alpha: pump total, actual paid and unit price independently optional, even when a card discount is selected. Blank cost remains null (not zero); actual paid takes priority, otherwise calculate from gross or unit price; nominal saving may be known independently. Tests cover both blanks, actual only, genuine zero. Existing cost stats propagate unknown amounts. Release pending.

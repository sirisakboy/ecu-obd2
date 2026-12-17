# Upstream review: `eculib` and `remap-core`

Review snapshots examined: `sirisakboy/eculib` commit `de0a28a85cd483f05dbba85585378ec4ab7210ff` and `sirisakboy/remap-core` commit `0b1e7e9ad84cda28556a87dfe5948b4987cdf82c`.

## What is incorporated

The existing Honda ECU identification catalog is now consumable by a small browser-side exact-ID resolver (`public/js/honda/ecu-id-profiles.js`). It normalizes ten-hex-digit IDs, returns all exact matches, and marks conflicting metadata as ambiguous instead of choosing a row. The capability result is explicitly metadata-only. This makes the existing catalog useful for discovery while avoiding the unsafe implication that an ID lookup verifies ROM geometry, checksum behavior, or fitment. Tests cover ambiguity and malformed/unknown IDs.

## What remains reference-only / not imported

- `eculib` is GPL-3.0 and Python/FTDI-oriented. Its Honda K-Line implementation includes low-level initialization, diagnostics, table access, ROM reads, erase/write/recovery methods. This project's existing JS/Kotlin transports already cover comparable read/diagnostic flows; copying its flash/write functionality would not be justified by generic model support. No GPL implementation was copied or vendored.
- `remap-core` is a research pack, not verified motorcycle support. Its CBR1000RR and CRF110F XDFs have unresolved ECU/applicability or address metadata and no verified checksum vectors; diagnostic samples are similarly unverified. These definitions and packet samples were not imported or made operational profiles.
- There is no validated ECU-specific DTC-clear procedure in these sources. No K-Line write frame or generic clearing procedure was inferred. DTC clear remains subject to this project's existing safety gate and verified procedure requirements.

## Safety and scope

The resolver is for discovery only. It does not authorize writes, flashing, map editing, checksum calculation, DTC OFF, or DTC clearing. Exact ECU part/software identity and independently validated service/protocol evidence remain necessary. USB-serial support also requires a suitable K-Line transceiver; TTL UART is not a vehicle-bus interface.

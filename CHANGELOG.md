# Changelog

## 0.1.0-alpha — 2026-11-27

First public alpha for the Anbernic RG477M running stock V1.32 firmware.

### Added

- Nine logical rendering presets from 1280×720 through 3840×2160, plus manual dimensions.
- Five-second previews with explicit Keep/Revert controls.
- Exact restoration of a pre-existing custom rendering override.
- Independent journaled rollback process that survives UI or primary-helper failure.
- Embedded loopback-only ADB pairing and connection; no root or separate Shizuku installation.
- Internal-panel power-off and brightness −1 modes.
- Screen recovery by volume key, notification, Quick Settings tile, external-display disconnect, or helper lease expiry.
- First-launch setup guide and connection diagnostics.
- Separate reporting of logical rendering size and physical display modes.

### Tested

- RG477M, stock V1.32, Android 14.
- Xreal 1S at a 1920×1200 physical signal and 60 Hz.
- Logical canvases through 3840×2160 with automatic rollback.
- Panel power-off and touch-active brightness −1 behavior.

### Known limitations

- This release does not select custom DisplayPort timings or force external refresh rates.
- A 4K logical canvas does not guarantee a 4K physical signal.
- TV compatibility, physical 4K60 output and firmware other than stock V1.32 remain unvalidated.
- The local helper must be reconnected after a reboot; the saved rendering size itself persists.

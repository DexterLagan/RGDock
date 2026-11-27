# Changelog

## 0.1.3-alpha — 2026-11-27

### Fixed

- The 1280×960 preset and manual 1280×960 entry no longer fail when stock V1.32 canonicalizes an override equal to the physical panel size as “no override.”
- Preview verification now compares the effective rendering size for explicit dimensions while still requiring the override to be cleared for the dedicated stock Reset action.

## 0.1.2-alpha — 2026-11-27

### Fixed

- Resolution previews keep a private, stable copy of the recovery code instead of depending on Android's replaceable `/data/app` installation path.
- An app update or reinstall can no longer leave a seemingly connected helper whose rollback process cannot start.
- RG Dock now detects outdated helpers during refresh, heartbeat, and display actions, safely shuts them down, and asks for one reconnect.
- Helper recovery retries one fresh local ADB connection if the vendor daemon drops a previously connected transport between its status check and helper startup.

## 0.1.1-alpha — 2026-11-27

### Fixed

- Pairing can no longer leave the app spinning indefinitely when a vendor ADB socket closes without reporting completion.
- When a pairing stream times out after Android has already saved the key, RG Dock verifies the authorization against the discovered connection port and treats it as successful.
- Helper startup now has a bounded wait and verifies the independently started helper instead of relying on shell-stream EOF.
- Notification pairing runs separately from display actions, while duplicate pairing attempts fail quickly with useful guidance.
- The UI action lock is released after pairing failures and timeouts.

### Changed

- The Connection page now shows a prominent **Connected and ready** state and hides pairing controls while the helper is active.
- Navigation, action buttons, form fields and resolution presets now grow with Android's font scale instead of clipping labels at medium or large text sizes.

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

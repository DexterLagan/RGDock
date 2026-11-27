# RG Dock 0.1.3-alpha validation

Validated on 27 November 2026 against an Anbernic RG477M running stock V1.32 firmware (Android 14).

## Automated checks

- Signed release build: successful.
- Android Lint release analysis: successful; known warnings are documented by the source and no lint errors remain.
- APK signature verification: Android APK Signature Scheme v2, RSA 3072-bit distribution key.
- Unit tests: 15 passed (6 safety-policy, 6 preview-journal and 3 bounded-operation tests).
- Release notification-pairing instrumentation test: passed on the RG477M.
- Embedded-ADB live harness: passed in both debug and signed release builds on the RG477M, including five-second rollback, Keep persistence, exact baseline restoration and recovery after killing the main helper process.
- The final 0.1.2 signed APK passed the complete live harness from a stopped-helper state in 22.895 seconds, then passed again in 21.728 seconds after the same APK was reinstalled while helper protocol version 3 remained alive. This reproduces the update lifecycle that broke rollback in 0.1.1-alpha.
- The final 0.1.3 signed APK passed an expanded 29.216-second live harness. It explicitly applied the 1280×960 preset, verified V1.32's canonical no-override report as an effective 1280×960 size, automatically restored 1920×1200, and completed the remaining Keep, rollback, helper-kill and reconnect checks.
- The helper's private recovery APK was verified under `/data/local/tmp` with shell-only `0600` permissions. After testing, the 1920×1200 override and original font scale 1.15 were intact.
- A clean disconnect followed by **Connect & enable controls** started helper protocol version 2 and returned to the connected Display page within six seconds; the same vendor stream remained indefinitely busy in 0.1.0-alpha.
- Connection-page controls and navigation labels were visually verified at Android font scales 1.15 and 1.5, then the device's original 1.15 setting was restored.

## Hardware observations

- 1920×1200 logical rendering was kept and remained usable on the internal panel and Xreal 1S glasses.
- Internal-panel power-off left the external picture active.
- Brightness −1 left the internal panel dark while retaining touch input.
- Both panel modes restored successfully.
- A 3840×2160 logical canvas was accepted and automatically restored after its preview. This does not establish a 4K physical DisplayPort signal.
- The tested external signal remained 1920×1200 at 60 Hz. Stock V1.32 did not expose 120 Hz for the glasses.

## Scope and remaining risk

This alpha was developed and validated on one Anbernic RG477M running stock V1.32 firmware, paired with Xreal 1S glasses. Every other device and firmware version is currently untested. Physical 4K60 TV output, other monitors and long-duration use remain unverified.

The app changes Android's logical rendering canvas. It does not select or invent physical DisplayPort timings, and it cannot guarantee recovery from an OS or kernel failure.

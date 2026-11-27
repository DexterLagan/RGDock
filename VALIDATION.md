# RG Dock 0.1.0-alpha validation

Validated on 27 November 2026 against an Anbernic RG477M running stock V1.32 firmware (Android 14).

## Automated checks

- Signed release build: successful.
- Android Lint release analysis: successful; known warnings are documented by the source and no lint errors remain.
- APK signature verification: Android APK Signature Scheme v2, RSA 3072-bit distribution key.
- Unit tests: 11 passed (5 safety-policy tests and 6 preview-journal tests).
- Release notification-pairing instrumentation test: passed on the RG477M.
- Embedded-ADB live harness: passed on the RG477M in the debug build, including five-second rollback, Keep persistence, exact baseline restoration and recovery after killing the main helper process.

## Hardware observations

- 1920×1200 logical rendering was kept and remained usable on the internal panel and Xreal 1S glasses.
- Internal-panel power-off left the external picture active.
- Brightness −1 left the internal panel dark while retaining touch input.
- Both panel modes restored successfully.
- A 3840×2160 logical canvas was accepted and automatically restored after its preview. This does not establish a 4K physical DisplayPort signal.
- The tested external signal remained 1920×1200 at 60 Hz. Stock V1.32 did not expose 120 Hz for the glasses.

## Scope and remaining risk

This is an alpha validated on one RG477M and Xreal 1S pair. Physical 4K60 TV output, other monitors, long-duration use and firmware other than stock V1.32 remain unverified. The signed release's full destructive-helper recovery harness could not be repeated in the final packaging session because the handheld was no longer reachable at its previous wireless-debugging address; the same application code passed that harness in the debug package, and the signed release passed its pairing path.

The app changes Android's logical rendering canvas. It does not select or invent physical DisplayPort timings, and it cannot guarantee recovery from an OS or kernel failure.

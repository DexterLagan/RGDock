# RG Dock

[![Release](https://img.shields.io/github/v/release/DexterLagan/RGDock?include_prereleases&label=download)](https://github.com/DexterLagan/RGDock/releases)
[![Android 14](https://img.shields.io/badge/Android-14-3DDC84?logo=android&logoColor=white)](#compatibility)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

**A safer external-display companion for the Anbernic RG477M.** Choose a larger Android rendering canvas, preview it with automatic rollback, and darken the handheld panel while keeping USB-C video active. No root, PC, or separate Shizuku installation is required after setup.

> [!IMPORTANT]
> RG Dock was developed and tested only on an **Anbernic RG477M running stock V1.32 firmware (Android 14)**. Every other device and firmware version is currently untested. This is an early hardware-specific release; read [Compatibility and limitations](#compatibility-and-limitations) before installing.

> [!CAUTION]
> **Use RG Dock at your own risk.** It changes low-level display state through Android's authorized shell interface. Incorrect settings, firmware differences, OS failures, or unsupported hardware can cause an unusable picture, data loss, instability, or device damage. The author and contributors provide no warranty and accept no responsibility or liability for damage to a handheld, display, accessory, data, or other property. Keep the device charged, test every mode, and understand the recovery methods before use.

![RG Dock connected Display page with resolution presets](docs/main-screen.png)

## Why RG Dock?

Stock firmware mirrors Android using the handheld's 1280×960 rendering size even when a larger external screen is connected. RG Dock exposes Android's logical rendering-size control through a local, user-authorized ADB helper. It adds a five-second confirmation timer and an independent recovery process so an unusable choice is automatically undone.

## Features

- First-launch setup popup and a setup guide available from Connection.
- Bounded pairing and helper-start operations that recover from vendor ADB streams which fail to report completion.
- Presets: 1280×960, 1280×720, 1600×900, 1920×1080, 1920×1200, 2560×1440, 2560×1600, 3200×1800, 3840×2160.
- Manual logical rendering dimensions (480–3840 per side, up to 3840×2160 total pixels, aspect ratio 2:5 through 5:2).
- Five-second preview with Keep and Revert. The previous override is preserved, including a pre-existing custom size.
- An independent shell process handles rollback if the Activity or primary helper disappears.
- Internal-panel power-off and brightness −1 modes. Brightness −1 retains touch input on the tested device.
- Physical volume-key restore, a recovery notification, Quick Settings tile and automatic panel restoration when the external display disconnects.
- Screen-off lease: if the app loses contact with the helper, the helper restores the panel after 30 seconds.
- Physical output timing and the monitor's supported modes are shown separately from rendering size.

## Included rendering presets

| Preset | Logical canvas | Typical use |
| --- | ---: | --- |
| Handheld | 1280×960 | Stock 4:3 layout |
| 720p | 1280×720 | Lightweight 16:9 output |
| 900p | 1600×900 | Balanced remote desktop or gaming |
| 1080p | 1920×1080 | TVs and 1080p monitors |
| 1200p | 1920×1200 | Xreal 1S and 16:10 displays |
| 1440p | 2560×1440 | 2.5K 16:9 displays and remote desktops |
| 1600p | 2560×1600 | 2.5K 16:10 displays |
| 1800p | 3200×1800 | High-resolution supersampling |
| 4K UHD | 3840×2160 | 4K-capable TVs or supersampling |

Manual dimensions are also supported within the app's safety bounds.

## Important distinction: rendering size vs video signal

This alpha changes **Android's logical rendering canvas**, using the same mechanism as `wm size`. It does not generate custom DisplayPort timings or force an unsupported refresh rate. A 3840×2160 canvas can be downscaled by the handheld to a lower-resolution video signal. It does not mean a connected 1920×1200 display is receiving 4K.

The app lists physical output modes reported by Android. **4K60 is only a supported video signal if the connected display AND stock firmware report it.** This alpha does not include a physical video-mode selector. On the development RG477M/Xreal 1S setup, stock firmware exposed 1920×1200 at 60 Hz externally. The internal panel's 120 Hz mode is independent.

## Download and install

Download the latest release APK from the [GitHub Releases page](https://github.com/DexterLagan/RGDock/releases). On the RG477M, allow installation from the app you used to open the APK, then launch **RG Dock**.

Android may warn that this is an unknown app because the APK is distributed directly rather than through Google Play. Verify the SHA-256 value shown in the release notes before installing.

## One-time authorization

1. Install the signed APK on the supported handheld.
2. Read the first-launch popup. Enable Developer options by tapping Build number seven times in Settings → About device.
3. Enable USB debugging and Wireless debugging in Developer options. Connect to Wi-Fi.
4. Open RG Dock → Connection → Begin pairing. Allow notifications.
5. In Wireless debugging, tap Pair device with pairing code. Leave that dialog open. Open the notification shade and enter the six-digit code in RG Dock's pairing notification. The app discovers the local pairing port.
6. Return to RG Dock, check the connection port (auto-discovered when possible), and tap Connect & enable controls. The connection port is different from the pairing port.
7. If local network discovery is unavailable, use manual port entry. Manual pairing may require split-screen so Android's pairing dialog remains open.

After reboot, the saved rendering size remains, but the helper must be started again through Connection. Pairing is normally retained. Port numbers may change. No PC is needed for this workflow.

## Changing resolution safely

1. Connect the external screen and open **Display**.
2. Choose a preset or enter a manual width and height.
3. Tap **Test for 5 seconds**.
4. Confirm that both the handheld and external picture remain usable.
5. Tap **Keep** before the timer expires. Otherwise RG Dock restores the exact previous setting automatically.

The recovery watchdog runs separately from the UI and primary helper. It also restores the previous size if the main helper is killed during the preview.

## Turning off the handheld panel

Connect an external display before turning off the internal panel. In Screen, select power-off or brightness −1. Press a physical volume key, use the notification's Screen on action, or unplug the external display to restore the panel. Touch remains live with brightness −1, including accidental touches.

Use Disconnect & restore internal screen before updating or uninstalling. A kept rendering size is intentionally not reset by disconnecting or uninstalling; to reset it, test the stock preset and keep it, or use `adb shell wm size reset`.

## Emergency recovery: restore the stock display

If a preview is still counting down, **do not press Keep**. Wait five seconds and RG Dock should restore the previous setting automatically. To restore a dark internal panel, press either physical volume key, unplug the external display, or use **Screen on** from RG Dock's notification. If the app remains usable, open **Screen**, choose **Restore internal screen**, then use **Connection → Disconnect & restore internal screen**.

If a resolution was kept and is unreliable, Android's `wm size reset` command removes the logical-size override and returns that device to its own native physical resolution. It does not assume 1280×960, so this is also the correct recovery command on an unsupported device.

### Recover from any computer with ADB

1. Download Google's official [Android SDK Platform Tools](https://developer.android.com/tools/releases/platform-tools) for Windows, macOS or Linux and extract the archive.
2. Open Terminal, PowerShell or Command Prompt in the extracted `platform-tools` folder.
3. Connect the Android device with a **USB data cable**. USB debugging must already be enabled. Accept the computer's debugging authorization on the device if prompted.
4. Confirm that ADB can see it:

   ```sh
   adb devices
   ```

5. Inspect and reset the logical resolution:

   ```sh
   adb shell wm size
   adb shell wm size reset
   adb shell wm size
   ```

   The final output should show the physical size without an `Override size` line.

6. Reboot if the display does not redraw correctly or the internal panel is still dark:

   ```sh
   adb reboot
   ```

On macOS or Linux, use `./adb` instead of `adb` if Platform Tools is not in your `PATH`. In PowerShell, use `.\adb.exe`. If `adb devices` reports `unauthorized`, unlock the device and accept its authorization prompt. A monitor, USB mouse, or dock can help reach that prompt when the internal picture is unusable.

> [!NOTE]
> ADB cannot bypass Android's authorization prompt. If no display works and the computer was never authorized, use a previously authorized computer or reconnect a working external monitor—through a USB-C dock that carries video and USB data if necessary—so the prompt can be accepted. A normal reboot can restore temporary panel power/brightness state, but a kept `wm size` override normally survives reboot and still requires the reset command.

If more than one Android device is listed, target the affected one explicitly using the serial shown by `adb devices`:

```sh
adb -s SERIAL shell wm size reset
adb -s SERIAL reboot
```

### Recover over Wireless debugging

Wireless ADB is useful when the USB-C port must remain connected to a monitor. The computer and Android device must be on the same local network, and that computer must already be authorized. Use the current address and connection port shown on Android's **Wireless debugging** page:

```sh
adb connect IP_ADDRESS:CONNECTION_PORT
adb -s IP_ADDRESS:CONNECTION_PORT shell wm size reset
adb -s IP_ADDRESS:CONNECTION_PORT shell wm size
```

The connection port is not the pairing port. A new computer must first be authorized from **Wireless debugging → Pair device with pairing code**:

```sh
adb pair IP_ADDRESS:PAIRING_PORT
adb connect IP_ADDRESS:CONNECTION_PORT
```

Enter Android's six-digit pairing code when requested. If Wireless debugging becomes unreachable, toggle it off and on to obtain a fresh connection port.

### Remove RG Dock and its remaining state

For a complete uninstall, reset the resolution **before** removing the app. The following sequence clears the logical-size override, stops the regular app, uninstalls it and restarts Android so any separate shell helper and temporary panel state are gone:

```sh
adb shell wm size reset
adb shell am force-stop dev.rgdock
adb uninstall dev.rgdock
adb reboot
```

RG Dock does not change display density. If density was changed separately with another tool, it can also be returned to the firmware default with `adb shell wm density reset`. Developer options, USB debugging and Wireless debugging are Android settings enabled by the user during setup; disable them manually afterward if they are no longer wanted. Android's Developer options also provides commands to revoke USB debugging authorizations and forget Wireless debugging pairings.

## Compatibility and limitations

| Item | Status |
| --- | --- |
| RG477M stock V1.32 / Android 14 | Supported target |
| Xreal 1S at 1920×1200 | Tested at 60 Hz |
| Internal-panel power-off | Tested |
| Brightness −1 with touch retained | Tested |
| Other RG477M firmware | Not yet validated |
| TVs and physical 4K60 output | Not yet validated |
| External 120 Hz on stock V1.32 | Not exposed by the tested firmware |

## Limits of recovery

The watchdog is independent of the UI and main helper, but no app can guarantee recovery from an OS/kernel crash, forced termination of all shell processes, or firmware that stops honoring commands. Only logical sizes are changed; custom monitor timings and monitor overclocking are not used.

This is an alpha tested on one handheld and Xreal 1S glasses. Test with a charged device before broad distribution. TV compatibility and 4K60 physical output have not been validated.

## Build

Install JDK 17, Android SDK platform 35 and build-tools 35.0.0. Set `ANDROID_HOME` to your SDK and run:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

To produce an unsigned release:

```sh
./gradlew :app:assembleRelease
```

To sign with your own keystore, set `RGD_KEYSTORE` (absolute path), `RGD_STORE_PASSWORD` and use key alias `rgdock`:

```sh
./gradlew :app:assembleRelease
```

The private signing key is intentionally not included in this public source archive. The initial distributor's private signing bundle is delivered separately. Retain the same key for future APK updates.

## Tests

`SafetyPolicyTest` and `PreviewJournalTest` cover bounds, injection rejection, exact restoration, timeout/Keep races, stale transaction IDs, failed recovery retry, idempotence and journal sharing. The hardware harness in `app/src/androidTest` checks embedded ADB connection, timeout restoration, persistence of confirmed changes and recovery after SIGKILL of the main helper.

The hardware tests intentionally change the device's resolution temporarily. Invoke them only on the supported charged development device, with user authorization. The `pairCode`, `pairPort` and `connectPort` instrumentation arguments are one-time/local setup data. Do not publish these values or device pairing keys.

## Architecture and privacy

- The app process has normal app privileges and only connects to local `127.0.0.1` ADB.
- NSD advertisements are filtered against this device's network interfaces; the app never connects to other discovered devices.
- ADB identity and a random 256-bit helper session token are stored in the app's private storage. Cloud and device-transfer backups are disabled.
- Helper RPC is loopback-only, token-authenticated, length-limited and allowlisted. There is no arbitrary shell execution endpoint.
- The primary helper targets the internal physical port only and polls for external disconnection.
- Resolution transactions use an atomic journal plus cross-process file locks. Each test starts a separate rollback process before applying a new size.
- Native display calls run only in the authorized shell helper; the regular app does not attempt to bypass hidden API restrictions.
- No accounts, analytics, ads or remote service. Internet permission is required for local sockets and wireless ADB.

## License

RG Dock source: Apache-2.0. Third-party libraries retain their respective licenses; see `THIRD_PARTY_NOTICES.md` and `third-party/`. LGPL pairing-library source and its native submodule source are bundled so recipients can rebuild or replace them. No additional restriction on reverse engineering for debugging library modifications is imposed.

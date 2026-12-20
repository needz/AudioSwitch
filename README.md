# AudioSwitch

AudioSwitch is an Android TV app for TCL TVs. When any Bluetooth audio device connects (headphones, earbuds, speakers or a Bluetooth soundbar), it switches the TV's sound output to Bluetooth. When the last one disconnects, it switches back to whatever output was in use before, such as TV speakers or an HDMI ARC soundbar.

## Screenshots

| Bluetooth device connected | Device disconnected, previous output restored |
|---|---|
| ![AudioSwitch after Powerbeats Pro connected: TV audio output is Bluetooth](docs/screenshots/connected.png) | ![AudioSwitch after the device disconnected: TV audio output restored to Auto](docs/screenshots/restored.png) |

## Compatibility

- **Bluetooth devices:** any paired device that connects to the TV for media audio (A2DP). Nothing is specific to a brand or model.
- **Previous output:** whatever was selected before Bluetooth, including TV speakers, HDMI ARC and Auto.
- **TVs:** TCL Android TV / Google TV models only. The app changes output through TCL's own system setting `tcl_device_out_type`, which other brands don't have. Other TCL models that use this setting should work but haven't been tested yet. Reports are welcome.
- **Tested setup:** TCL G17 on Android 14 (firmware V8-0015T01-LF1V121), with Powerbeats headphones over Bluetooth and a Sonos Beam on HDMI ARC.

## Project history

AudioSwitch 1.5.0 renames the package ID to `local.audioswitch`, supports any paired and connected Bluetooth A2DP audio device, and restores the previous non-Bluetooth TV output on disconnect.

## Using the app

Open AudioSwitch from Apps on the TV. Pause suspends future switching and leaves the current output alone. Resume checks the current connection. Sync now rechecks without needing to reconnect. Exit with Back. Force stop disables Android event delivery until you open the app again.

Any paired Bluetooth audio device that connects to the TV for media audio (A2DP) triggers switching. The app does not initiate pairing, take a device away from a phone, change volume, or start playback. The Android TV remote does not count as an audio device.

The app selects TCL Bluetooth mode 4 on connection, remembers the previous non-Bluetooth output, and restores that output when all Bluetooth audio devices disconnect (settling through Auto/HDMI ARC when returning to ARC-capable modes to avoid TCL's ARC mute race). Output selection can change abruptly, so keep listening volumes comfortable. The app uses the TV's current volume for each device.

## Permissions and installation

Android supplies A2DP connection events and boot events. TCL firmware also requires the AUTO_START app operation to be allowed for AudioSwitch. If the app switches only while open, check that its Auto-start permission is still allowed. The app requests Bluetooth Connect to match the device, Receive Boot Completed for startup, and Write Secure Settings to set the single TCL Global key `tcl_device_out_type`. Android grants broader access than that single key. This app has no Internet permission. ADB is only used for setup. Android TV firmware updates may change TCL's output modes.

For a fresh reinstall, connect ADB to the same TV, use the signed APK and run the following with only that TV selected. A normal update with the same signing key retains grants. Open the app once.

```sh
adb install --no-incremental -r --user 0 AudioSwitch.apk
adb shell pm grant --user 0 local.audioswitch android.permission.BLUETOOTH_CONNECT
adb shell pm grant --user 0 local.audioswitch android.permission.WRITE_SECURE_SETTINGS
adb shell cmd appops set --user 0 --uid local.audioswitch AUTO_START allow
adb shell cmd appops write-settings
adb shell am start --user 0 -n local.audioswitch/.MainActivity
```

### Reboot verification on TCL

On the tested firmware (V8-0015T01-LF1V121) the package-only AUTO_START setting reverted to ignore after reboot. The UID setting above survived a full restart. AudioSwitch has its own Android UID. Using the package name with --uid resolves that ID even if it changes after reinstalling.

After a restart, leave AudioSwitch closed. Wait for the TV to finish loading and reconnect ADB if checking logs. Run these commands soon after startup.

```sh
adb shell cmd appops get --user 0 --uid local.audioswitch AUTO_START
adb shell logcat -d -s AudioSwitch:I
adb shell settings get global tcl_device_out_type
```

Look for `Uid mode: AUTO_START: allow`. The package row may still show `ignore`. Confirm that the log includes `Received Boot` and that connecting or disconnecting your Bluetooth audio device changes the output. The TV can remember the last selected output even when Android blocks automatic startup.

To remove the app, disconnect your Bluetooth audio devices, select your usual output (such as HDMI ARC) on the TV if necessary, then use Settings → Apps → AudioSwitch → Uninstall. Android removes its permissions with the app.

## Development

Open the AudioSwitch directory in Android Studio. The Android app module lives under `app/src/main`. The app targets API 34 and compiles with SDK 35. The Gradle wrapper uses 9.3.1 with the Android Gradle plugin 9.1.0.

Run `./gradlew :app:policyTest :app:assembleRelease` from the project root. The release APK is `app/build/outputs/apk/release/app-release.apk` when signing is configured. For the install commands above, use that path or a copy named `AudioSwitch.apk`. Debug builds have a separate application ID. Use the release variant for updates to the installed TV app.

The owner-only sibling folder `../.AudioSwitch-signing` holds the original private keystore and its password. Back it up privately and keep it outside source control. Gradle leaves release builds unsigned if those files are missing. The signing key is needed for updates that retain the existing TV installation.

The alternative `bash build.sh` uses the original SDK platform 33 and Build Tools 33.0.0 in the macOS Library SDK, Android Studio's bundled R8, Java and Python 3. It reads the same local signing files or BEAM_KEY and BEAM_PASS. Run `python3 tools/generate_art.py` with Pillow to regenerate the app icon and launcher banner.

# tvOS 27 Home (Android TV System Launcher)

An Android TV System Launcher (`HOME` / `LEANBACK_LAUNCHER`) designed 1:1 after **Apple tvOS 26/27 (Liquid Glass)**, supporting both **简体中文** and **English**, full TV remote D-pad navigation, preloaded cinema Top Shelf posters, and a built-in LAN Web Upload server.

## Key Features

- **1:1 Apple tvOS 27 Layout**: Full-bleed edge-to-edge Top Shelf hero poster, single top-right Liquid Glass time & profile pill, floating Liquid Glass Dock capsule, and smoothly scrolling app library grid below.
- **Dedicated Apple tvOS Settings App in Dock**: Features a bespoke metallic concentric gear icon distinct from Android's native system Settings.
- **Preloaded & Custom Posters + Built-in LAN Web Upload**: Includes 5 preloaded 16:9 cinema posters and a built-in `NanoHTTPD` upload web page (`http://<TV-IP>:8088`) so you can upload custom posters directly from your phone or computer over Wi-Fi.
- **Full TV Remote (D-Pad) Support**:
  - `Left/Right/Up/Down` spatial navigation across Top Bar, Poster switcher (`^`), Dock, and All Apps grid
  - `OK / Enter` to launch apps, toggle Control Center, or change settings
  - `Long-Press OK` or `Menu` for context menu, folders, pinning, hiding, and uninstalling
  - **Jiggle Mode** live D-pad app reordering
  - `Back` from All Apps smoothly returns to the Dock
- **Liquid Glass Control Center & Aerial Screensaver**: Volume controls, Wi-Fi/Bluetooth quick tiles, Sleep Timer, multi-user profiles, Dynamic Text scaling, and 4 procedural Aerial screensavers.
- **Auto-Versioning & Root APK Export**: Every `assembleDebug` / `assembleRelease` build automatically increments `version.properties` and exports the latest APK to the repository root (`tvOS27Home-v<version>-<variant>.apk`).

## Build

```powershell
gradle testDebugUnitTest assembleDebug
```

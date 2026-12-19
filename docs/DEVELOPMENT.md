# Development notes

For people building or changing Sisyphus. Player documentation is in `README.md`; the release checklist is `RELEASING.md`. Engine, input-mapping and device-test findings are in `NOTES.md`; changes that other Twinport apps copy from `core/` are in `CORE-CHANGES.md`.

## Modules

- `core`: engine-independent pieces meant to move to a shared library: touch-controls policy, pause menu, pixel-styled panels, paged notebook, generic companion, companion host interface, per-game companion registry, `Presentation` window.
- `puzzlescript`: vendored engine player, `PuzzleScriptView`, `GistId`, `GistFetcher`, `GameCache`, input mapping.
- `app`: the in-app start screen (`MainActivity`, never an Android home screen) and `PlayActivity`.

Per-game companions: implement `GameCompanion` and call `CompanionRegistry.register(gistId) { ... }`. None exist yet.

## Launcher, browser and saves

- `MainActivity` (start screen) and `BrowseActivity` use `LauncherUi`: pixel buttons from `core`, D-pad or stick to move, A to tap, B to go back.
- The browser reads the official gallery list `https://www.puzzlescript.net/games_dat.js` once when the user asks (`GalleryRepo`), keeps `id`, `title` and `author` in `filesDir/gallery.json`, and downloads a game's script only when the user picks it. Entries link either a play page (`url`) or an editor page (`source`) to name the gist. The real file ends in a trailing comma, which `GalleryParser` strips.
- Save export and import (ADR 0006): `SaveArchive` writes `notes/<gist id>/...`, `progress.json` (the player's localStorage entries, read through a hidden WebView on the `puzzlescript.net` origin by `ProgressStore`) and `games.json` (ids, titles, authors; no scripts). Import keeps the state from before as `filesDir/saves.previous.zip`, restores notebooks and progress, and downloads listed games that are missing.

## Building

Needs JDK 17 and an Android SDK with platform 36 and build-tools 36.0.0. Point `local.properties` (gitignored) at the SDK. If the path has spaces, use a symlink, because sdkmanager and some Gradle tasks break on spaces.

```
export JAVA_HOME=<jdk17>
echo "sdk.dir=<android-sdk>" > local.properties
./gradlew test assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. A cold build on a slow external drive took 6 to 9 minutes.

## Release build

`./gradlew assembleRelease` builds `app/build/outputs/apk/release/`.

- **Signing** reads `TWINPORT_KEYSTORE`, `TWINPORT_KEY_ALIAS`, `TWINPORT_STORE_PASSWORD` and `TWINPORT_KEY_PASSWORD` from `~/.gradle/gradle.properties` or from environment variables of the same name. It is the one Twinport release key (ADR 0006). If any is missing (or the keystore file does not exist) the build still succeeds and produces `app-release-unsigned.apk`, and prints a warning. To force an unsigned build, pass the four names empty: `-PTWINPORT_KEYSTORE= -PTWINPORT_KEY_ALIAS= ...`. Nothing about the key is in this repo.
- `debuggable` is off. Sisyphus has no debug-only intent extras; `PlayActivity` is not exported.
- Minify (R8) is off.
- Version: `versionName 0.1.0`, `versionCode 1` in `app/build.gradle.kts`. Bump both for each release.

## Tests

`./gradlew test` (JUnit; `org.json` is a test dependency because the one in `android.jar` is a stub). Tests may only use tiny original scripts written for them. Never add a real PuzzleScript game, not even as a fixture (see "Never ships games" in the README and `docs/reference/redistribution.md` in the core repo).

## Device test procedure (dual-screen handheld)

Use the device's serial with `-s` on every command. Never run kill-server, disconnect, reconnect, reboot, root, usb or tcpip.

1. `adb -s <serial> install -r <apk>`.
2. `adb -s <serial> shell dumpsys SurfaceFlinger --display-id` and `dumpsys display` map the logical companion display (2) to its physical ID for `screencap -d`.
3. Launch: `adb -s <serial> shell am start -n io.github.twinportgames.sisyphus/.MainActivity`. In the app, tap Download next to Heroes of Sokoban (gist 6860122). If the network or rate limit fails, seed the cache: push a `script.txt` with `run-as` (debug builds only) into `files/puzzlescript/6860122/script.txt`.
4. Tap Play. The game shows on the main screen and the companion on display 2.
5. For controller input use physical-device injection, not `input keyevent` (that comes from a virtual device): `sendevent <pad node> ...` (node found with `getevent -lp`; the code table is in `NOTES.md`). Debug log: `adb shell setprop log.tag.SisyphusInput D`, then `logcat -s SisyphusInput`.
6. Screenshot both displays before and after tapping the companion Undo and Restart buttons (`input -d 2 tap x y`): `adb -s <serial> exec-out screencap -p -d <physicalId> > shot.png`.
7. Also check single-screen mode (drawer) by disabling the second display if possible, the pause menu and the touch-controls setting.

## Licence notes

- The vendored player has two edits against upstream (see `puzzlescript/src/main/assets/puzzlescript/NOTICE.txt`). One replaces the GPLv2 RIFFWAVE.js encoder, which upstream embeds, by an original `MakeRiff` in the same script slot. It is only used when the browser has no Web Audio (`AUDIO_CONTEXT` undefined); the WebView has Web Audio, so effects go through the unchanged sfxr to AudioBuffer path. When re-vendoring a newer upstream, redo both edits.

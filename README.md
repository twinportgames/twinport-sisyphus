# Sisyphus

Sisyphus is a dedicated Android app for playing [PuzzleScript](https://github.com/increpare/PuzzleScript) games (Sokoban-style block-pushing puzzles), with a companion screen on dual-screen handhelds. It is one app of the Twinport series (`io.github.twinportgames.sisyphus`). It runs only PuzzleScript; other engines get their own apps.

## What it does

- Runs the official PuzzleScript standalone player in a WebView, fully offline.
- Lists a shelf of 25 hand-picked games (`app/src/main/assets/shelf.json`: titles, authors, gist IDs and source pages only) and downloads any PuzzleScript game by gist ID or URL (`puzzlescript.net/play.html?p=<id>`, `editor.html?hack=<id>`, gist URLs).
- Maps the controller's reported keycodes directly to PuzzleScript keys (no face-button layout setting): D-pad, hat and left stick move, A action, B undo, Y restart, Start/Select/Back open an in-app pause menu (Resume, Restart level, Touch controls, Back to shelf). Keyboard: arrows, X, Z, R.
- Setting "Touch controls: Auto / On / Off" (in the pause menu). Auto hides the Undo and Restart buttons after physical gamepad input and shows them again after a touch. The notepad is always usable.
- When a second display (`DISPLAY_CATEGORY_PRESENTATION`) is present, shows a companion screen on it: attribution, level number, big Undo and Restart buttons, a controls reference and a finger-drawing notepad saved per level. In single-screen mode the same panels sit in a slide-out drawer.
- The companion screen uses the running game's own palette and pixel scale, and shows only what the game itself shows (no level list, names or totals).
- No FPS counter in Sisyphus (a reusable one lives in `core`, switched off here).

## Never ships games

No game script is bundled or committed. Games are downloaded at the user's request from their authors' public gists, cached on the device under `filesDir/puzzlescript/<id>/`, and shown with attribution and a link back to the source. Each game belongs to its author. `.gitignore` excludes any `script.txt`.

## Modules

- `core`: engine-independent pieces meant to move to a shared library: touch-controls policy, pause menu, pixel-styled panels, notepad, generic companion, companion host interface, per-game companion registry, `Presentation` window.
- `puzzlescript`: vendored engine player, `PuzzleScriptView`, `GistId`, `GistFetcher`, `GameCache`, input mapping.
- `app`: the in-app start screen (`MainActivity`, never an Android home screen) and `PlayActivity`.

Per-game companions: implement `GameCompanion` and call `CompanionRegistry.register(gistId) { ... }`. None exist yet.

## Licence

MIT, copyright Twinport contributors (see `LICENSE`). The vendored PuzzleScript player is MIT too (see `puzzlescript/src/main/assets/puzzlescript/LICENSE-PuzzleScript.txt` and `NOTICE.txt`). No AGPL code is included.

## Build

Needs JDK 17 and an Android SDK with platform 36 and build-tools 36.0.0. Point `local.properties` (gitignored) at the SDK. If the path has spaces, use a symlink, because sdkmanager breaks on spaces.

```
export JAVA_HOME=<jdk17>
echo "sdk.dir=<android-sdk>" > local.properties
./gradlew test assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. A cold build on a slow external drive took 6 to 9 minutes.

## Device test procedure (Retroid Pocket Duo)

Use the device's serial with `-s` on every command. Never run kill-server, disconnect, reconnect, reboot, root, usb or tcpip.

1. `adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`
2. `adb -s <serial> shell dumpsys SurfaceFlinger --display-id` and `dumpsys display` to map the logical companion display (2) to its physical ID for `screencap -d`.
3. Launch: `adb -s <serial> shell am start -n io.github.twinportgames.sisyphus/.MainActivity`. In the app, tap Download next to Heroes of Sokoban (gist 6860122). If the network or rate limit fails, seed the cache: push a `script.txt` with `run-as` into `files/puzzlescript/6860122/script.txt`.
4. Tap Play. The game shows on the main screen and the companion on display 2.
5. Start and move with physical-device injection, not `input keyevent` (that comes from a virtual device): `sendevent /dev/input/event8 ...` (node found with `getevent -lp`; see NOTES.md for the code table). Debug log: `adb shell setprop log.tag.SisyphusInput D`, then `logcat -s SisyphusInput`.
6. Screenshot both displays before and after tapping the companion Undo and Restart buttons (`input -d 2 tap x y`): `adb -s <serial> exec-out screencap -p -d <physicalId> > shot.png`.
7. Also check single-screen mode (drawer) by disabling the second display if possible, the pause menu and the touch-controls setting.

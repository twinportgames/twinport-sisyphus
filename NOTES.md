# Notes

## Engine

- Vendored: `src/standalone_inlined.txt` of github.com/increpare/PuzzleScript at commit `8abf7da0ba8a5d183751933387fb23f2be890999` (2026-12-09), copied to `puzzlescript/src/main/assets/puzzlescript/player_template.html`. MIT, LICENSE and NOTICE alongside. One edit: the author contact email in an error string was replaced with plain text, because the repo takes no personal data (the pre-commit hook blocks it).
- The template is filled at runtime like the engine's own `buildStandalone.js`: literal replacement of `"__GAMEDAT__"` with an escaped JS string (`<`, U+2028/2029 escaped), title, homepage, colours. The "hack" link (which POSTs to puzzlescript.net) is dropped. The template makes no network requests; the WebView blocks network loads and sub-resources anyway.
- Saved progress is keyed by the engine on `document.URL`, so each game loads under a stable `https://www.puzzlescript.net/play.html?p=<id>` base URL.
- Keys are injected like the engine's mobile controls do: set `lastDownTarget = canvas`, then call `onKeyDown/onKeyUp({keyCode})`. Gamepad buttons are caught in `dispatchKeyEvent`, since a WebView does not turn them into DOM key events reliably.

## Gist API findings (observed 2026-12-18, unauthenticated)

- `https://api.github.com/gists/6860122` (Heroes of Sokoban): 200. Files `readme.txt` and `script.txt` (so the fetcher selects `script.txt` by name). `owner` is null (anonymous gist), so the author comes from the script's `author` line. html_url `gist.github.com/anonymous/6860122`.
- `https://api.github.com/gists/219a7db6511dad557b84` (Mirror Isles hack ID): **works as a gist ID.** Owner `Draknek`; files `Mirror Isles` and `script.txt`. Editor `hack=` IDs are gist IDs.
- Rate limit: 60 requests/hour per IP, headers `x-ratelimit-limit/remaining/reset`. Fetcher behaviour: on 403/429 it waits for `Retry-After`, or until `x-ratelimit-reset` when remaining is 0, or 2s then 4s exponential; if the wait exceeds 20s or 3 attempts fail it throws `RateLimited` and the UI says to retry later. Truncated files are fetched from `raw_url`.
- A catalogue of 158 verified IDs is in the core repo (`docs/sisyphus-puzzlescript-catalogue.md`).

## Input mapping

No face-button layout setting (ADR 0011 amendment, 2026-12-18): the app uses the keycodes the device reports. The device's own system toggle decides which physical button sends which code.

| Physical (Retroid Pocket Controller, `/dev/input/event8`, Android device name "Retroid Pocket Controller") | Linux code | Android event | Sisyphus |
|---|---|---|---|
| A (south) | BTN_GAMEPAD/SOUTH 304 | `KEYCODE_BUTTON_A`, src 0x501 | action (X) |
| B (east) | BTN_EAST 305 | `KEYCODE_BUTTON_B` | undo (Z) |
| X (north) | BTN_NORTH 307 | `KEYCODE_BUTTON_X` | unmapped |
| Y (west) | BTN_WEST 308 | `KEYCODE_BUTTON_Y` | restart (R) |
| L1/R1/L2/R2 | 310-313 | `KEYCODE_BUTTON_L1/R1/L2/R2` | unmapped |
| Select / Start | 314 / 315 | `KEYCODE_BUTTON_SELECT/START` | open or close the menu |
| Mode, thumb clicks | 316-318 | `KEYCODE_BUTTON_MODE/THUMBL/THUMBR` | unmapped |
| Back | KEY_BACK 158 on the same node | `KEYCODE_BACK`, then the back callback | open or close the menu |
| D-pad | ABS_HAT0X/Y (-1,0,1) | `MotionEvent` src 0x1000010 `AXIS_HAT_X/Y`, **not keys** | move |
| Left stick | ABS_X/ABS_Y (+-32767) | `AXIS_X/AXIS_Y` (about +-0.92 at 30000) | move (deadzone 0.5, repeat 300 ms then 140 ms) |

Findings:
- The D-pad arrives as HAT axes. The old code only handled `KEYCODE_DPAD_*`, so hat presses depended on Android's synthetic key conversion; it also mapped X/L1 to undo and R1 to restart, and swapped A/B by layout. Those are the likely sources of the reported mismatches. Now hat, stick and `KEYCODE_DPAD_*` all move, and only A, B, Y, Start/Select are mapped.
- Synthetic `adb shell input keyevent` events come from virtual device -1 and are not what the pad sends. Inject with `sendevent /dev/input/event8 <type> <code> <value>` (the shell user is in group `input`), for example `1 304 1`, `0 0 0`, `1 304 0`, `0 0 0` for an A press, and `3 16 1`, `0 0 0`, `3 16 0`, `0 0 0` for a D-pad right press.
- Physical events carry device id 10 (varies) and source `GAMEPAD` or `JOYSTICK`. "Physical gamepad input" for the touch-controls Auto mode means device id >= 0 and one of those sources. The source constants share a button class bit, so each is matched in full (a keyboard source is not a gamepad).
- Debug log: `adb shell setprop log.tag.SisyphusInput D`, then `adb logcat -s SisyphusInput`. Logs every key, hat/stick motion, back and touch (at error priority because this device drops lower ones). Reset with `setprop log.tag.SisyphusInput ""`.
- Back: with the back-invoked callback registered (API 33+), `KEYCODE_BACK` reaches `dispatchKeyEvent` and then the callback once per press. A 250 ms debounce guards against a second path (`onBackPressed`).
- The Touch controls setting only governs the companion/drawer Undo and Restart buttons (the app has no other on-screen buttons). Touches on the game view itself (the engine's swipe gestures) are untouched.

Device test 2026-12-18 (S2, serial the test device), all via `sendevent` on the pad node: hat and stick moved the player exactly one cell (138 px) per press; B undid, Y restarted; A and the other buttons logged with the codes above; Start, Select and Back opened and closed the menu; D-pad moved the selection and A chose; Touch controls cycled Auto, On, Off, Auto (preference persisted); in Auto, pad input hid the companion Undo/Restart and a companion touch showed them; menu "Restart level" restarted; "Back to shelf" returned to `MainActivity`. Screenshots: core repo `work/sisyphus/s2-*.png`. Not separately proven with a visible effect: A in-game (action does nothing visible in this level; the physical A reaching the activity as `BUTTON_A` and choosing menu entries is confirmed). Other agents' apps took focus often; every injection was guarded by a focus check, but one stick injection (ABS_X, 0.1 s) went out unguarded while the focus was elsewhere, and a user was also using the pad during the run.

## Companion

- Style from the engine: `state.bgcolor`, `state.fgcolor` and cell width / sprite size, polled every 400 ms. Panels are flat, notched-corner, non-anti-aliased, monospace.
- Level number counts reached non-message levels only. No total, list or names.
- Notepad PNGs: `filesDir/puzzlescript/<id>/notes/level_<n>.png`, transparent with ink in the game's text colour. Strokes undo one at a time until the page is saved (level change or pause), then the page is flattened.
- Notepad pages are stretched to the view, so the drawer and companion screen (different aspect) distort old notes slightly.

## Device test status (Retroid Pocket Duo, 2026-12-18, run 2)

Serial used: the mDNS name `the test device` (quoted). Physical display IDs: display 0 = `4630947039571902866` (port 146), companion display 2 = `4630946671160541331` (port 147). Screenshots are in the core repo's gitignored `work/sisyphus/`.

Passed:
- Debug build installs and launches; `MainActivity` lists the shelf.
- In-app download of Heroes of Sokoban (gist 6860122) worked over the network ("Downloaded Heroes of Sokoban by Jonah Ostroff"; GitHub allowed it, so no `run-as` seeding was needed).
- Play: the engine runs on the main display (title screen, then level 1) and the generic companion appears on display 2 in the game's own palette (yellow on black here). It shows title, author, the gist source line, "LEVEL 1" once in a level (nothing on the title screen), UNDO and RESTART, a controls reference and the notepad.
- Key injection (`input -d 0 keyevent`): X starts, DPAD_RIGHT moved the player 138 px (one cell) per press (x 366 to 918 after four presses).
- Companion touch (`input -d 2 tap`): UNDO moved the player back one cell (918 to 780). RESTART returned it to the start (366).
- (Run 2 tested an Xbox/Nintendo layout setting. It was removed in S2; see Input mapping.)
- Notepad: a two-stroke X drawn with `input -d 2 swipe` was saved when the game closed, as `files/puzzlescript/6860122/notes/level_1.png`.
- Game progress persists between runs (the title screen offers "continue").

Not tested:
- Single-screen drawer (cannot turn display 2 off without touching system settings). The code path is the same panels in a `DrawerLayout`.
- A physical controller; face-button codes were sent as key events.
- Mirror Isles and the rest of the shelf were not downloaded on device (rate limit is 60 per hour; the API call for Mirror Isles was checked with curl only).

Problems seen and fixed or noted:
- The RESTART label was clipped at 1280x960, so button text now shrinks to fit (fixed, re-checked on device).
- The first launches showed a black game view with a small Android-robot image at the top left. It appeared on a first WebView start and went away on a fresh launch, and I did not find the cause. If it comes back, run `adb logcat -s PuzzleScriptView`. Console messages from the player go to that tag at debug level. Logcat on this device drops many app log lines, so use a live `logcat` while launching.
- Another agent's Parabox app took the foreground several times, so for a short while my key events (DPAD_RIGHT twice, BUTTON_B, BUTTON_Y) went to Parabox's language screen. Later runs checked `topResumedActivity` before each key. Nothing was changed in Parabox or Butterscotch.

## Left alone

- GLOSSARY.md defines "Companion" as a separate native app; the companion screen here uses that word for the screen content. Code says "companion screen" where possible.
- Launcher UI is functional only; a design pass comes later.
- The `shelf.json` source page for several games is the gist page, not an author page.

## Notebook device test (S3, 2026-12-19, Duo)

Two modes (browse, edit) verified with touch on display 2 (`input -d 2`), 1280x960 at 320 dpi. Old `level_1.png` migrated into a page on first launch; SNAP, ink, text, flip, L1 flip (sendevent) and persistence across an app restart all worked. The soft keyboard appears on display 2. Screenshots: core repo `work/sisyphus/s3-*.png`. After the test the app's notebook, prefs and WebView localStorage were backed up to `work/save-backups/` in the core repo and cleared; the engine rewrites its own localStorage key on every load, so the title screen still shows "continue". Not tested: single-screen drawer, PixelCopy (Void Stranger path), keyboard panning when a note sits below the keyboard.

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

Android reports BUTTON_A at the south position and BUTTON_B at the east position. Xbox layout: A (bottom) = action (X), B (right) = undo (Z). Nintendo layout: confirm is the right button, so BUTTON_B keycode = action and BUTTON_A = undo; the controls reference prints the labels as printed on a Nintendo pad (A right, B bottom). Also: X/L1 undo, Y/R1 restart, Start escape, Select toggles the drawer. This interpretation of ADR 0011 should be checked on hardware.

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
- Xbox layout: BUTTON_A did not undo, BUTTON_B undid one move, BUTTON_Y restarted.
- Nintendo layout (set in the menu radio): BUTTON_B did not undo (action), BUTTON_A undid one move, BUTTON_Y restarted. The controls reference printed "A (right) action, B (bottom) undo". This matches the design above.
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

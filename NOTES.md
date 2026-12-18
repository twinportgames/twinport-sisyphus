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

## Device test status

**Not done.** When I reached the install step, `the test device` was no longer in `adb devices` (only an mDNS entry with a different serial). Per the safety rules I did not connect, reconnect or use the other serial. Build and tests pass; follow the procedure in README.md. No screenshots exist yet.

## Left alone

- GLOSSARY.md defines "Companion" as a separate native app; the companion screen here uses that word for the screen content. Code says "companion screen" where possible.
- Launcher UI is functional only; a design pass comes later.
- The `shelf.json` source page for several games is the gist page, not an author page.

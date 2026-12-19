# Core changes: spike S3, paged notebook

For syncing into `twinport-voidstranger/core/`. Package here is `io.github.twinportgames.sisyphus.core`; the Void Stranger copy uses `io.github.twinportgames.core`, so change the `package` line and the imports on copy. All paths are under `core/` unless noted.

## New files (copy as is, then fix the package)

| File | What it is |
|---|---|
| `src/main/kotlin/.../core/Notebook.kt` | Pure model: `Stroke`, `TextNote`, `NotebookPage`, `Notebook` (add after current, delete, move, flip, indicator "3 / 12", JSON in and out). No Android classes except `org.json`. |
| `src/main/kotlin/.../core/NotebookStore.kt` | Plain file IO: `notebook.json` (atomic write), orphan PNG cleanup, corrupt-file backup, migration of `level_N.png` into pages tagged "LEVEL N". The migration regex and tag text are Sisyphus-specific; Void Stranger can pass its own or skip it (its notepad pages used plain string keys, so write a small migration for those keys if saved notes matter). |
| `src/main/kotlin/.../core/NotebookHooks.kt` | `NotebookHooks` (the interface Void Stranger implements: `dir`, `pageTag()`, `captureTopScreen(cb)`), `NotebookPalette` (colours derived from bg and fg), `PageGeometry` (4:3 page box). |
| `src/main/kotlin/.../core/NotebookView.kt` | The notebook UI, in two modes. **Browse** (default): large page preview, flip arrows, "+" and an indicator ("3 / 12" plus the tag), nothing else; tap the preview to edit, swipe it to flip, long-press it for DELETE PAGE / MOVE EARLIER / MOVE LATER. **Edit**: a full-screen layer added to `overlayHost` with exactly WRITE, SHOT, DRAW, UNDO, DONE; DRAW opens a small popover (pen size S/M/L, ERASER, REDO, palette swatches). Autosave. Constructor: `NotebookView(context, hooks, canvasHeightPx = null, overlayHost = { null })`. Uses 4:3 page geometry, `NotebookPalette`, no anti-aliasing, monospace text. |
| `src/test/kotlin/.../core/NotebookTest.kt` | JUnit: model, ordering, JSON, migration, palette, geometry. |

## Update: touch-only companion (ADR 0015), no focus model

Hands-on play showed that a notebook "focus" state and a focusable companion window broke the game input (held buttons never got their key-up) and hid the controls reference. ADR 0015: the companion screen is touch-only and the controller only controls the game. So:

1. **No controller shortcuts on the companion.** L1/R1 page flipping is removed: `NotebookView.onKey`, `GameCompanion.onKey`, `onGameInput`, `onDrawerChanged`, the focus state and the "L1 R1" hint are all gone. Flipping is the arrows and a swipe on the preview. L1/R1 reach the game (PuzzleScript ignores them).
2. **The companion `Presentation` never takes key focus.** `CompanionPresentation` (changed) adds `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL` in `onCreate`, so it still gets touches. Exception: while a text note is typed, `NotebookHooks.onTextEditing(true)` lets the app call `CompanionPresentation.setTyping(true)` (clears NOT_FOCUSABLE so the soft keyboard can attach), and `onTextEditing(false)` restores it. The Void Stranger copy of `CompanionPresentation` needs the same flags and `setTyping`; its joystick-motion forwarding stays (it matters less now, since focus no longer leaves the game).
3. **No stuck keys.** New `HeldKeys.kt` (pure, with `HeldKeysTest.kt`): `down`, `up`, `releaseAll`. The game activity keeps one `HeldKeys`, and calls `releaseAll` (sending key-up for each key, and stopping stick/D-pad repeat) on `onWindowFocusChanged(false)`, `onPause`, opening the pause menu and the start of text typing. Any app that forwards held keys to a game should do the same.
4. **No controller hints anywhere in the notebook UI.** Grep of `core/` for `L1`, `R1`, `shoulder` finds nothing; the earlier "L1 R1" suffix on the page label (S3) is deleted. Void Stranger's synced copy must drop the same string, and any other text that mentions a controller button for notebook navigation.
5. **The controls reference is always visible.** Touch-controls Auto mode hides only the touch Undo/Restart buttons (the S3 change that tied the reference to that setting is reverted).

API changes in core: `NotebookHooks.onTextEditing(active)` (new, default no-op), `CompanionHost.setTextEditing(active)` (new, Sisyphus-only), `NotebookView.flip` commits an open text edit first.

## Deleted

- `src/main/kotlin/.../core/NotepadView.kt`: replaced by `NotebookView`. Void Stranger's copy of `NotepadView` can be removed once its companion uses the notebook.

## Changed

- `build.gradle.kts`: added `testImplementation("org.json:json:20231013")`, because `org.json` in `android.jar` is a stub in JVM tests.
- `src/main/kotlin/.../core/CompanionPresentation.kt`: not focusable, see the update above (Void Stranger's copy differs; merge by hand).
- `src/main/kotlin/.../core/Companion.kt` (Sisyphus-only; Void Stranger did not copy it): `CompanionHost.captureTopScreen(cb)`; `CompanionHost.setTextEditing(active)`; `GameCompanion.isTextEditing`. Only the idea matters for Void Stranger.
- `src/main/kotlin/.../core/GenericCompanion.kt` (Sisyphus-only): shows `NotebookView` instead of `NotepadView` (edit layer over a wrapping `FrameLayout`, notebook gets 72% of the width). Not copied to Void Stranger.

`PixelViews.kt` is unchanged here, but `NotebookView` uses `PixelStyle(bg, fg, unit)` and `PixelButton(context, label: () -> String, onTap)` with `filled`, `textSizePx` and `applyStyle`. Void Stranger's rewritten `PixelViews.kt` (bitmap `PixelFont`) must still offer those, or `NotebookView` needs a one-line adaptation for each missing member. `NotebookView` draws its own page text with a monospace paint; swap in `PixelFont` for the notes and label if Void Stranger wants the bitmap font there.

## Hooks the Void Stranger app wires up

1. Implement `NotebookHooks`: `dir` = app-private folder for the save slot or game; `pageTag()` = the floor, only when the game shows it right now (ADR 0012), else null; `captureTopScreen` = `PixelCopy.request(surfaceView, bitmap, listener, handler)` then call `onResult` on the main thread (mind the Unity `SurfaceView`, and recycle nothing the callback still needs).
2. Pass `overlayHost` = the root `FrameLayout` of the companion screen, so the edit layer covers it. Do not map any controller button to the notebook (ADR 0015).
3. The text field sets `IME_FLAG_NO_EXTRACT_UI`, otherwise the soft keyboard goes full-screen on the 1280x960 display. While `isTextEditing` is true, do not forward soft-keyboard key events from the companion window to the game (Sisyphus does this in `PlayActivity.typingNote`).
4. Implement `onTextEditing` (focusable only while typing), and release held keys as in the update above.
5. Call `save()` on pause and `close()` on destroy.

## App-side changes in Sisyphus (not core)

- `puzzlescript/.../PuzzleScriptView.kt`: `captureCanvas` reads the engine's `<canvas>` with `toDataURL`, so the snapshot has no drawer or menu in it.
- `app/.../PlayActivity.kt`: `captureTopScreen`, keyboard-typing guard, `HeldKeys` release on focus loss, pause and menu, `setTextEditing`.

# Launcher update (browser, save export)

- `PixelViews.kt`, `PixelButton`: new optional `detail` (smaller second line), `tag` (right-aligned word) and `leftAligned` for list rows; `enableKeyFocus()` makes the button reachable by D-pad and stick, drawn inverted while focused, and tapped by A, Enter or D-pad centre. Existing users (companion, pause menu) are unchanged because focus is off by default.

# Licence change: GPL-2.0-or-later

Sisyphus is now `GPL-2.0-or-later` (user decision, 2026-12-19; it was MIT). The only GPL component the vendored player ever had is RIFFWAVE.js, whose header says "GNU General Public License version 2" with no "or later", so the project took the or-later form of v2 for our code. `core/` is shared with the AGPL-3.0 Void Stranger app: GPL-2.0-or-later code may be combined into an AGPL-3.0 work (the "or later" is exercised), so copying `core/` there stays compatible. The PuzzleScript player stays MIT (credited in `NOTICE`). The original WAV encoder that replaced RIFFWAVE.js is kept (tested); it is not required by the licence now, but it leaves GPL-3.0-or-later open as a one-line change.

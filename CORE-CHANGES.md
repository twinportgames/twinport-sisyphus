# Core changes: spike S3, paged notebook

For syncing into `twinport-voidstranger/core/`. Package here is `io.github.twinportgames.sisyphus.core`; the Void Stranger copy uses `io.github.twinportgames.core`, so change the `package` line and the imports on copy. All paths are under `core/` unless noted.

## New files (copy as is, then fix the package)

| File | What it is |
|---|---|
| `src/main/kotlin/.../core/Notebook.kt` | Pure model: `Stroke`, `TextNote`, `NotebookPage`, `Notebook` (add after current, delete, move, flip, indicator "3 / 12", JSON in and out). No Android classes except `org.json`. |
| `src/main/kotlin/.../core/NotebookStore.kt` | Plain file IO: `notebook.json` (atomic write), orphan PNG cleanup, corrupt-file backup, migration of `level_N.png` into pages tagged "LEVEL N". The migration regex and tag text are Sisyphus-specific; Void Stranger can pass its own or skip it (its notepad pages used plain string keys, so write a small migration for those keys if saved notes matter). |
| `src/main/kotlin/.../core/NotebookHooks.kt` | `NotebookHooks` (the interface Void Stranger implements: `dir`, `pageTag()`, `captureTopScreen(cb)`), `NotebookPalette` (colours derived from bg and fg), `PageGeometry` (4:3 page box). |
| `src/main/kotlin/.../core/NotebookView.kt` | The notebook UI, in two modes. **Browse** (default): large page preview, flip arrows, "+" and an indicator ("3 / 12" plus the tag), nothing else; tap the preview to edit, swipe it to flip, long-press it for DELETE PAGE / MOVE EARLIER / MOVE LATER. **Edit**: a full-screen layer added to `overlayHost` with exactly WRITE, SHOT, DRAW, UNDO, DONE; DRAW opens a small popover (pen size S/M/L, ERASER, REDO, palette swatches). L1/R1 via `onKey` flip in browse mode only. Autosave. Constructor: `NotebookView(context, hooks, canvasHeightPx = null, overlayHost = { null })`. Uses 4:3 page geometry, `NotebookPalette`, no anti-aliasing, monospace text. |
| `src/test/kotlin/.../core/NotebookTest.kt` | JUnit: model, ordering, JSON, migration, palette, geometry. |

## Deleted

- `src/main/kotlin/.../core/NotepadView.kt`: replaced by `NotebookView`. Void Stranger's copy of `NotepadView` can be removed once its companion uses the notebook.

## Changed

- `build.gradle.kts`: added `testImplementation("org.json:json:20231013")`, because `org.json` in `android.jar` is a stub in JVM tests.
- `src/main/kotlin/.../core/Companion.kt` (Sisyphus-only; Void Stranger did not copy it): `CompanionHost.captureTopScreen(cb)`; `GameCompanion.onKey`, `onGameInput`, `onDrawerChanged`, `isTextEditing`. Only the idea matters for Void Stranger.
- `src/main/kotlin/.../core/GenericCompanion.kt` (Sisyphus-only): shows `NotebookView` instead of `NotepadView`. Not copied to Void Stranger.

`PixelViews.kt` is unchanged here, but `NotebookView` uses `PixelStyle(bg, fg, unit)` and `PixelButton(context, label: () -> String, onTap)` with `filled`, `textSizePx` and `applyStyle`. Void Stranger's rewritten `PixelViews.kt` (bitmap `PixelFont`) must still offer those, or `NotebookView` needs a one-line adaptation for each missing member. `NotebookView` draws its own page text with a monospace paint; swap in `PixelFont` for the notes and label if Void Stranger wants the bitmap font there.

## Hooks the Void Stranger app wires up

1. Implement `NotebookHooks`: `dir` = app-private folder for the save slot or game; `pageTag()` = the floor, only when the game shows it right now (ADR 0012), else null; `captureTopScreen` = `PixelCopy.request(surfaceView, bitmap, listener, handler)` then call `onResult` on the main thread (mind the Unity `SurfaceView`, and recycle nothing the callback still needs).
2. Pass `overlayHost` = the root `FrameLayout` of the companion screen, so the edit layer covers it. Call `NotebookView.onKey(event)` for `KEYCODE_BUTTON_L1/R1` before the game sees them; it consumes them only in browse mode while the notebook has focus (touched, or the drawer is open via `setDrawerOpen`). Call `onGameInput()` for any other physical pad input to hand focus back.
3. The text field sets `IME_FLAG_NO_EXTRACT_UI`, otherwise the soft keyboard goes full-screen on the 1280x960 display. While `isTextEditing` is true, do not forward soft-keyboard key events from the companion window to the game (Sisyphus does this in `PlayActivity.typingNote`).
4. Call `save()` on pause and `close()` on destroy.

## App-side changes in Sisyphus (not core)

- `puzzlescript/.../PuzzleScriptView.kt`: `captureCanvas` reads the engine's `<canvas>` with `toDataURL`, so the snapshot has no drawer or menu in it.
- `app/.../PlayActivity.kt`: `captureTopScreen`, L1/R1 routing, drawer open/close listener, keyboard-typing guard.

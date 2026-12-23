# twinport-notebook

The companion notebook's model and its delete rule, shared by every port with a notepad (ADR 0013). Kotlin Android library, minSdk 30, no dependencies, no Android classes beyond `org.json`; all of it is JVM-tested. Source lives here; port repos carry a vendored copy of this directory and never edit it.

It holds no drawing. Each port draws its notebook with its own font and shades (ADR 0012) and is touch-only (ADR 0015).

## What is in it

- **`Notebook`, `NotebookPage`, `Stroke`, `TextNote`**: pages, ink, notes, per-page undo and redo, JSON.
- **`NotebookStore`**: `notebook.json` plus the PNG layers in one folder; `write` deletes layers no page uses.
- **`DeleteConfirm`, `Zone`**: the YES/NO rule before anything is destroyed: a notebook's "DELETE THIS PAGE?" (touch) and a launcher's "REMOVE GAME DATA?" (touch and pad).

## Deleting a page

Every notepad deletes the same way. A port has no other delete path: no armed button, no SURE? second tap.

1. DELETE PAGE in the page menu calls `confirm.open(eventTime)` and the port draws the box: `DeleteConfirm.QUESTION`, `YES` plain, `NO` filled.
2. Every touch goes to the box while `confirm.isOpen`. A port with its own buttons calls `confirm.tap(Tap.YES | Tap.NO | Tap.OUTSIDE, eventTime)`; a port that draws on a canvas calls `confirm.tap(x, y, layout, eventTime)`.
3. `Answer.DELETE`: call `notebook.deleteCurrent()`, show `DeleteConfirm.DELETED`. `Answer.CANCEL`: hide the box. `Answer.NONE`: do nothing.
4. While `notebook.canUndoDelete`, show an `UNDO` control; it calls `notebook.undoDelete()` and the page returns to its slot with its ink, notes and undo steps.
5. Call `notebook.expireUndo()` on every other notebook change the port makes itself (ink, a note, a snapshot, a page undo) and when the game closes, before the last save. `addPage` and `moveCurrent` expire it themselves; flipping pages does not.

The rules the box follows:

- **NO is the default** and a tap outside the box is NO.
- **Dead time**: for `DeleteConfirm.DEAD_MS` (300 ms) after it opens every tap is ignored, so a double tap on DELETE PAGE neither deletes nor dismisses.
- **Event time**: pass `MotionEvent.eventTime` (or `SystemClock.uptimeMillis()` where the port has no event), never wall-clock time.
- **Layout**: NO in line with the DELETE PAGE tap, YES farther away, both inside the box and apart. Pin the port's layout with `Layout.problems(deleteTapZone)` in a test; it must be empty. `DeleteConfirm.canvasLayout(pageY)` is the layout for the 256-wide native canvas.
- **Held layers**: `referencedFiles()` includes the held page's PNG layers, so a save while UNDO is offered does not delete them. After `expireUndo()` the next save does.

## Launcher questions (pad and touch)

A launcher asks before it destroys anything (game data, a downloaded game, saves) with the same `DeleteConfirm`; it never confirms by a second press of the same button ("SURE?", "DELETE?", "TAP AGAIN"). Launchers are controller-driven (ADR 0014), so the box also takes the pad:

- **The focus starts on NO** at every `open(eventTime)`. Draw `confirm.focus` filled.
- **YES needs a deliberate move, then a press**: `confirm.move(dx, dy, layout, eventTime, repeatCount)` for a D-pad or stick push (it moves only when the other button lies that way), or `move(Tap.YES, ...)` for a port with its own buttons; then `confirm.press(eventTime, repeatCount)` for A.
- **B or Back is NO**: `confirm.back(eventTime, repeatCount)`.
- **Dead time and repeats**: for 300 ms after it opens every press and move is ignored, and a key repeat (`repeatCount > 0`) is always ignored. Pass `KeyEvent.eventTime`.
- **Touch** is as on the companion: `tap(...)`, NO default, outside is NO, same dead time.
- While `confirm.isOpen` every key and touch goes to the box; the launcher consumes Back. Call `dismiss()` when the launcher is paused.
- **Wording**: `DeleteConfirm.REMOVE_QUESTION` and `REMOVE_NOTE` for game data; the font, shades and box are the port's (ADR 0012). Pin the layout with `Layout.problems(zoneOfTheRowThatOpensIt)`.

## First frame

A notebook view that renders in its constructor must render **after** every stored property the render reads is initialised. Kotlin runs property initialisers and `init` blocks in source order, so an `init { render() }` placed above `private val pageX = 16` draws with `pageX == 0` (Void Stranger's notepad drew flush left for one frame, fixed in its d91eb25). Put the first render in an `init` block at the end of the class, and make layout constants `const val` or getters. This cannot be enforced from here; pin it in the port with a first-frame test that compares the constructor's frame with the frame after a redraw (Void Stranger's `CompanionFirstFrameTest`).

## Integration

Run `uv run --project tools portkit sync-notebook <port repo>` (it copies this directory into the port and writes `NOTEBOOK_SOURCE` with the core commit), then `include(":twinport-notebook")`, `implementation(project(":twinport-notebook"))`, and import from `io.github.twinportgames.notebook`. A port that had its own `Notebook.kt`, `NotebookStore.kt` or `DeleteConfirm.kt` deletes them and their tests; the saved `notebook.json` format is unchanged (version 1; `native` is optional).

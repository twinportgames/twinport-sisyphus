---
name: Sisyphus
description: Launcher and gallery chrome for a controller-first PuzzleScript player, drawn as a sheet of construction grid.
colors:
  ground: "#F7F7F4"
  rule: "#D3DBFB"
  ink: "#16181D"
  ink-soft: "#4A4E5A"
  blue: "#2F5BFF"
  blue-tint: "#E6ECFF"
  white: "#FFFFFF"
typography:
  wordmark:
    fontFamily: "CellFont (5x5 cell-built letterforms, drawn, not a font)"
    fontSize: "40dp (5 cells of 8dp)"
    lineHeight: 1
  title:
    fontFamily: "sans-serif (Roboto on device)"
    fontSize: "20dp"
    fontWeight: 700
    letterSpacing: "0"
  body:
    fontFamily: "sans-serif (Roboto on device)"
    fontSize: "15sp"
    fontWeight: 400
    lineHeight: 1.2
    letterSpacing: "0"
  input:
    fontFamily: "sans-serif (Roboto on device)"
    fontSize: "17sp"
    fontWeight: 400
  detail:
    fontFamily: "sans-serif (Roboto on device)"
    fontSize: "14dp"
    fontWeight: 400
    letterSpacing: "0"
  label-action:
    fontFamily: "sans-serif-medium (Roboto Medium on device)"
    fontSize: "18dp"
    fontWeight: 500
    letterSpacing: "0.1em"
  label:
    fontFamily: "sans-serif-medium (Roboto Medium on device)"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: 1.2
    letterSpacing: "0.12em"
  label-confirm:
    fontFamily: "sans-serif (Roboto Bold on device)"
    fontSize: "15dp"
    fontWeight: 700
    letterSpacing: "0.08em"
rounded:
  none: "0dp"
spacing:
  step: "8dp"
  cell: "24dp"
  pad: "16dp"
components:
  game-row:
    backgroundColor: "{colors.ground}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.none}"
    height: "72dp"
    padding: "0 16dp 0 36dp"
  game-row-focus:
    backgroundColor: "{colors.blue}"
    textColor: "{colors.white}"
  game-row-pressed:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.white}"
  side-cell:
    backgroundColor: "{colors.ground}"
    textColor: "{colors.ink}"
    rounded: "{rounded.none}"
    size: "72dp"
  side-cell-focus:
    backgroundColor: "{colors.blue}"
    textColor: "{colors.white}"
  side-cell-armed:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.white}"
    typography: "{typography.label-confirm}"
  button-action:
    backgroundColor: "{colors.ground}"
    textColor: "{colors.ink}"
    typography: "{typography.label-action}"
    rounded: "{rounded.none}"
    height: "48dp"
    padding: "0 16dp"
  button-action-focus:
    backgroundColor: "{colors.blue}"
    textColor: "{colors.white}"
  button-primary:
    backgroundColor: "{colors.ground}"
    textColor: "{colors.blue}"
    typography: "{typography.label-action}"
    rounded: "{rounded.none}"
    height: "48dp"
    width: "192dp"
    padding: "0 16dp"
  button-primary-focus:
    backgroundColor: "{colors.blue}"
    textColor: "{colors.white}"
  input:
    backgroundColor: "{colors.white}"
    textColor: "{colors.ink}"
    typography: "{typography.input}"
    rounded: "{rounded.none}"
    height: "48dp"
    padding: "0 16dp"
  input-focus:
    backgroundColor: "{colors.blue-tint}"
    textColor: "{colors.ink}"
  status-band:
    backgroundColor: "{colors.blue-tint}"
    textColor: "{colors.ink}"
    typography: "{typography.label}"
    padding: "0 16dp"
---

# Design System: Sisyphus

Units: the app is native Android Views (no Compose). `dp` is density-independent pixels, `sp` is font-scaled. Source of truth: the `Grid` object and the drawing code in `app/src/main/kotlin/io/github/twinportgames/sisyphus/GridViews.kt`, and the layout builder in `LauncherUi.kt`.

## Overview

**Creative North Star: "The Construction Sheet"**

The launcher and gallery are drawn on a sheet of construction grid, the same grid PuzzleScript games are built on. An off-white ground carries a faint blue hairline grid at a 24dp pitch. Content is registered to it: every height is a whole number of cells, the side margins centre a whole number of columns, and the grid scrolls with the content. Screen titles are not set in a font. They are built cell by cell from 5x5 letterforms, so the wordmark reads as something made on the grid. The reference is a Crouwel grid specimen. The build turns down the category's usual stack of rounded cards on a dark ground.

The system is dense, flat and ruled. Games sit in one ruled table: square-cornered boxes with 2dp ink rules, neighbouring rows sharing a rule, no gaps. A single blue does all the signalling: list headings, the primary action, and focus. Focus fills the whole box blue and adds a white cursor cell, so the D-pad position can be read from across the room and never depends on colour alone.

**Scope.** This system covers the app's own chrome: the launcher (`MainActivity`) and the gallery (`BrowseActivity`). The play screen, the pause menu and the companion screen are **not** in this system. They take each running game's own palette and pixel scale (Twinport ADR 0012) through `core/PixelViews.kt`. Do not apply these tokens there.

**Key Characteristics:**
- A visible 24dp hairline grid, with every edge registered to it.
- Cell-built titles (5x5 glyphs at 8dp cells), never a display font.
- One ink, one blue, one pale blue tint, on an off-white ground.
- Square corners and 2dp rules everywhere. No shadows.
- Focus is shown by fill plus a cursor cell, never by colour alone.

## Colors

A near-monochrome drafting palette: ink on off-white paper, with a single drafting blue for everything that signals.

### Primary
- **Drafting Blue** (`blue`): focus fill and focus rule on every control; the outline, label and slash of the primary action (GALLERY); list section headings and their 1dp hairline. On the ground it measures 4.8:1, and white on it 5.2:1.
  - *Unverified rendering note:* a device capture (docs/screenshots) sampled the focused fill lighter than this token, an even lift of about 12% white on every channel. In the same capture the 1dp section hairline read close to the token, and the Sheet read exactly. The app uses `Theme.DeviceDefault.NoActionBar` with no `defaultFocusHighlightEnabled` override, and `GridButton` has no background drawable, so the platform's default focus highlight drawn over the focused view is a likely cause. Display colour handling is the other candidate. At the rendered value, white 14dp author and status text drops to about 4.2:1. The token stays normative. Do not tune it to match a capture.

### Neutral
- **Sheet** (`ground`): the page, window background, and system bar colour (light status and navigation bars). Also the resting fill of every button.
- **Grid Line** (`rule`): the hairline grid only, 1px wide at the device's density (half a dp, at least 1px), on whole pixels.
- **Drafting Ink** (`ink`): rules of every box, titles, labels, and the cell-built wordmark. It is also the pressed fill and the armed (confirm) fill.
- **Pencil** (`ink-soft`): secondary text: author lines at rest, notes, input hints (7.7:1 on the ground).
- **Blue Wash** (`blue-tint`): the status band behind progress and error messages, the text field's focus fill, and text selection highlight.
- **Paper White** (`white`): the text field's resting fill, all text and the cursor cell on a solid (focused, pressed or armed) box, and the faint seams that keep the grid visible through the wordmark's cells (20% white).

### Named Rules
**The One Blue Rule.** Blue is the only chromatic colour. It marks what you can act on now: focus, the primary action, the heading of a list. Do not add a second accent.

**The Solid Means Live Rule.** A box goes solid only for state: blue when focused, ink when pressed or armed. Text on a solid box is always white, author line included.

## Typography

**Display:** CellFont, a set of 5x5 drawn letterforms (A to Z; unknown characters leave a gap), drawn with the grid visible through them.
**Body and labels:** the system `sans-serif` family (Roboto on the device), in regular, medium and bold. No font is bundled. An OFL face may replace it only if it is approved and credited in NOTICE.

**Character:** a drawn, gridded wordmark set against plain, quiet system sans. The display carries the identity, and the text stays out of the games' way.

### Hierarchy
- **Wordmark** (cell-built, 8dp cells, 40dp tall, ink): screen titles only (SISYPHUS, GALLERY), top left in a two-cell header.
- **Title** (bold, 20dp): the game title on a row.
- **Label, action** (medium, 18dp, 0.1em tracking, caps): button labels such as GALLERY, BACK, SEARCH, DOWNLOAD.
- **Input** (regular, 17sp): text field entry and hint.
- **Body** (regular, 15sp, 1.2 line height, Pencil): notes under the header and at the foot of a list.
- **Detail** (regular, 14dp): the "by Author" line on a row.
- **Label** (medium, 14, 0.12em tracking, caps): list section headings in blue and the status band in ink (14sp); the row status word PLAY, GET or CONTINUE (14dp, drawn).
- **Label, confirm** (bold, 15dp, 0.08em tracking): the armed word (DELETE?).

Text that would overflow is scaled down to fit its box instead of being cut off.

### Named Rules
**The Built, Not Typed Rule.** Screen titles are built from CellFont cells on the grid. Never set a screen title in a system or display font.

**The Caps Are Labels Rule.** Tracked caps are for short labels: button words, status words and list headings. Notes and other sentences are sentence case. (The status band currently sets whole messages in caps; that is recorded as drift, not as a rule.)

## Layout

- **Grid:** pitch `cell` (24dp, rounded to whole pixels). Columns = (screen width − 2 cells) / cell. The side margin centres those columns, and the drawn grid is offset to meet the content's edges.
- **Vertical rhythm:** content starts one cell from the top and ends two cells from the bottom. Text blocks (notes, status band) snap their height up to whole cells, so whatever follows starts on a grid line. A section heading is one cell tall, one cell below what precedes it. Buttons and input rows are two cells tall, one cell below.
- **Header:** two cells tall. Wordmark on the left, buttons on the right, each 8 cells wide (192dp). Adjacent header buttons share a rule.
- **Game table:** rows three cells (72dp) tall. The main button takes the remaining width, followed by square side cells (72 × 72dp) for SOURCE and, on downloaded games, DELETE. Consecutive rows join into one ruled table with no gaps.
- **Pairs:** two buttons side by side split on whole columns and share their middle rule. An input row is a field plus an 8-cell action button.
- **Inner spacing:** `step` (8dp) sub-grid, with `pad` (16dp) inner padding in buttons, fields and the status band. On rows, the 8dp cursor cell plus a 12dp gap gives a 36dp title inset, kept at rest too so the title does not move when focus arrives.
- **Order:** single column, scrolling. On the launcher: header, note, status, On this device, Shelf, Add a game, Saves, attribution note. On the gallery: header, note, search row, status, count heading, rows (40 per page, then MORE), REFRESH LIST, attribution note.
- **Focus restore:** a re-render puts focus back on the same item by key (else the item now at its position) and keeps the scroll position.

### Named Rules
**The Registration Rule.** Every edge lands on a line of the visible grid. Heights are whole cells, and anything of arbitrary height snaps up to whole cells.

## Elevation & Depth

Flat. There are no shadows and no elevation. Depth and grouping come from 2dp ink rules, shared rules between neighbours, and solid fills for state. The hairline grid is the only texture.

### Named Rules
**The Ruled, Not Lifted Rule.** Separate things with rules and grid registration. Never use a shadow, glow or blur.

## Shapes

Square corners everywhere (0dp). Boxes are drawn as filled rectangles: top and right rules are always drawn, and bottom and left rules are left to a neighbour when one exists, so a table never doubles a rule. Rules are 2dp (rounded to whole pixels), and the focused text field's rule is 4dp. Marks inside boxes are 2.5dp square-capped strokes: the diagonal slash, the source arrow (an arrow leaving its corner) and the delete cross. The wordmark is a field of square cells with 20% white seams.

## Components

### Buttons
Square, ruled and two cells tall, with labels in tracked medium caps.
- **Action (secondary):** ink rules, ink label centred, Sheet fill.
- **Primary:** blue rules and blue label set left, with a diagonal slash at the right edge (a 2.5dp stroke, 36% of the height). There is one per screen at most; today it is GALLERY in the launcher header.
- **Focus:** blue fill and blue rules, white label, and a white 8dp cursor cell at the left edge. A focused action button also gains the slash, so focus adds a mark as well as a colour.
- **Pressed:** ink fill and ink rules, white label.

### Game rows
The signature component: one row per game in a ruled table.
- **Content:** bold title, the author line ("by Author") below it in Pencil, and the status word (PLAY, GET, CONTINUE) right-aligned in tracked caps.
- **Focus:** blue fill, white title, author and status, and the white cursor cell at the left.
- **Side cells:** square cells with drawn marks. SOURCE (an arrow) is on every row, so attribution is always one press away. DELETE (a cross) appears on downloaded games only, and it is armed: the first press fills the cell ink and shows DELETE?, and only a second press deletes. Losing focus disarms it.
- **Side cell focus:** blue fill and blue rules, with the drawn mark turned white. Side cells carry no cursor cell; the inverted mark is their non-colour cue.

### Inputs / Fields
- **Style:** Paper White fill, 2dp ink rule, square corners, 17sp regular ink text, Pencil hint, 2dp ink caret.
- **Focus:** Blue Wash fill and a 4dp blue rule. Both fill and rule weight change, not only colour.
- Always paired with its action button on the same row, sharing a rule.

### Section headings
Each list's heading: tracked caps in blue (14sp medium) with a 1dp blue hairline running to the right edge, one cell tall. These are the only heading over each list, not kickers over another headline.

### Status band
A single message line in tracked medium ink on a Blue Wash band, snapped to whole cells. It is hidden while empty.

### Wordmark (CellTitle)
The screen title built from CellFont at 8dp cells. On first show it fills in a short sweep along the diagonal (420ms, decelerating), once per title per launch, not on every re-render.

## Do's and Don'ts

### Do:
- **Do** derive every height and margin from `cell` (24dp) and `step` (8dp), and snap text blocks up to whole cells.
- **Do** show focus with a solid fill plus a non-colour cue: the cursor cell on buttons and rows, the mark inverted to white on side cells, or the 4dp rule and wash on fields.
- **Do** put a SOURCE cell on every game row and show the author on every row, in white when focused.
- **Do** arm destructive actions with a confirm word (DELETE?) on the first press.
- **Do** keep light system bars in the Sheet colour so the page runs edge to edge.
- **Do** use drawn strokes (2.5dp, square caps) for marks inside cells.

### Don't:
- **Don't** round corners or add shadows, glows or cards on a dark ground.
- **Don't** set screen titles in a font. Build them from CellFont.
- **Don't** introduce a second accent colour. Blue is the only chromatic colour.
- **Don't** let a focus state rely on colour alone.
- **Don't** apply this system to the play screen, pause menu or companion. They follow the game's own palette (ADR 0012).
- **Don't** bundle game art in the chrome. Rows carry text and drawn marks only.

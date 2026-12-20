---
version: 1
slug: "thub-twinportgames-sisyphus-launcherui-kt-3fac35ee"
primary_target: "app/src/main/kotlin/io/github/twinportgames/sisyphus/LauncherUi.kt"
related_targets: ["app/src/main/kotlin/io/github/twinportgames/sisyphus/MainActivity.kt","app/src/main/kotlin/io/github/twinportgames/sisyphus/BrowseActivity.kt"]
---

# Launcher and gallery

Scope: the launcher (MainActivity) and gallery (BrowseActivity) chrome. Mode: operate. The play screen, pause menu and companion keep each game's own palette (ADR 0012) and are out of scope.

Audience and job: a handheld puzzle player picking a downloaded game back up with the D-pad, or finding a new one. Constraints: controller-first with visible focus that does not rely on colour alone; native Android Views; no bundled game art; system fonts unless an OFL face is approved.

## Direction contract

THESIS: The launcher is a sheet of construction grid, the same grid PuzzleScript games are made on; it refuses the category's stack of rounded cards on a dark ground.
OWN-WORLD: Off-white ground ruled with a faint blue 24 dp hairline grid; ink #16181D, one blue #2F5BFF with a pale blue tint; wordmark and screen titles built cell by cell from 5x5 glyphs; square-cornered 2 dp ink boxes; small tracked caps labels; a single diagonal slash on primary actions.
STORY: The player sees their downloaded games first, picks one and is playing in two presses; the shelf, the gallery and the tools follow below.
FIRST VIEWPORT: Cell-built SISYPHUS top left at 8 dp cells, GALLERY button top right; ON THIS DEVICE label, then game rows 64 dp tall in 2 dp ink boxes (title, author, CONTINUE or PLAY on the right, SRC and DEL cells beside). The focused row fills blue with white text and a filled cursor cell at its left edge.
FORM: Crouwel grid specimen, challenger fused with the product (the user's pick over the assigned sliding-tile tray). seed:110dd2f93d8f4dac
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

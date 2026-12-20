# Sisyphus

Sisyphus is an Android app for playing [PuzzleScript](https://www.puzzlescript.net/) games: Sokoban-style block-pushing puzzles made by many authors. It is built for handhelds with a gamepad, and on dual-screen handhelds it puts a companion screen with a notebook on the second display. It is one app of the Twinport series.

**Sisyphus contains no games.** You download each game from its author's public link. The games belong to their authors.

![The Sisyphus start screen: downloaded games in a ruled table on a blue construction grid, the first row focused](docs/screenshots/launcher.png)

## Getting games

- **On this device** lists the games you have downloaded, at the top of the start screen. CONTINUE means the game has saved progress. The arrow cell opens the game's source page; the cross cell deletes the game, and asks DELETE? first.
- **The shelf** lists 25 hand-picked games, with title, author and a link to the author's page. Choose GET to download one, then PLAY. A downloaded game is stored on your device and plays offline.
- **The gallery** (top right) lists the games of the [PuzzleScript gallery](https://www.puzzlescript.net/Gallery/), with a search by title or author. Pick one to download it from its author and play.
- **Any other game:** under Add a game, enter a gist ID or a link (`puzzlescript.net/play.html?p=...`, `editor.html?hack=...` or a GitHub gist link) and choose DOWNLOAD.
- Downloads come from GitHub, which allows a limited number of requests per hour without an account. If you hit the limit, the app says so; try again later.

![The gallery: a search box and the list of gallery games with their authors](docs/screenshots/gallery.png)

## Controls

| Input | Action |
|---|---|
| D-pad, left stick | Move |
| A | Action (the game's "X") |
| B | Undo |
| Y | Restart level |
| Start, Select, Back | Open or close the pause menu (Resume, Restart level, Touch controls, Back to shelf) |
| Keyboard | Arrow keys, X, Z (undo), R (restart) |

The app uses the button codes your device reports, so which physical button is A or B follows your handheld's own setting. Touch controls (pause menu) can be Auto, On or Off. Auto hides the on-screen Undo and Restart buttons while you use a gamepad and shows them again when you touch the screen.

## Companion screen

When a second display is present, Sisyphus shows a companion screen on it: the game's title and author, the level number, large Undo and Restart buttons, a controls reference and the notebook. It uses the running game's own colours and shows only what the game itself shows. It is touch-only: the controller always drives the game. On a single-screen device the same panels sit in a slide-out drawer.

![Kettle by Stephen Lavelle on its first level: the game on the main display (left), and the companion on the second display (right) with the title, LEVEL 1, Undo and Restart, the controls and an empty notebook](docs/screenshots/kettle-side-by-side.png)

## Notebook

Each game has its own notebook of pages, saved automatically. A page can hold a snapshot of the game screen, freehand drawing and text. Browse mode shows one page at a time with arrows to flip (or swipe), "+" to add a page, and a long-press menu to delete or move a page. Tap a page to edit it with WRITE, SHOT, DRAW, UNDO and DONE. A page is tagged with the level number only when the game is showing a level.

## Saves

Your game progress (kept by the PuzzleScript player), downloaded games and notebooks live in the app's private storage. They are removed if you uninstall the app, so export them first.

- **EXPORT SAVES** writes one zip file to a place you choose: your progress in every game, the list of downloaded games, and your notebooks.
- **IMPORT SAVES** reads that zip back, on the same device or a new one. It downloads the listed games again from their authors and restores your progress and notebooks.

## Credits

- [PuzzleScript](https://github.com/increpare/PuzzleScript) by Stephen Lavelle (increpare) and contributors, MIT licence. Sisyphus runs its standalone player.
- Every game is the work of its author, shown with attribution and a link to the source. The shelf includes games by Jonah Ostroff, Alan Hazelden, Tyler Glaiel, David Skinner, Joshua Minor, Stephen Lavelle, beekie, galactical, Rosden Shadow, CHz, wryandbeary and Ali Nikkhah. If you are an author and want a game removed from the shelf, open an issue.
- Third-party code inside the player and its licences: see `NOTICE`.
- The launcher and gallery screenshots show Sisyphus's own screens; the game titles and authors listed in them are their authors'. The play screenshot shows the first level of [Kettle](https://github.com/increpare/PuzzleScript/blob/master/src/demo/kettle.txt) by Stephen Lavelle (increpare), which ships in the MIT-licensed PuzzleScript repository.

Sisyphus is not affiliated with PuzzleScript or any game author.

## Licence

MIT licence (`MIT`), copyright Twinport contributors. The text is in `LICENSE`, and `NOTICE` lists third-party code. The PuzzleScript player Sisyphus runs is MIT-licensed and keeps that licence.

## For developers

Build, release and device-test notes: `docs/DEVELOPMENT.md`, `RELEASING.md`.

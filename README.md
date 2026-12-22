# Sisyphus

Sisyphus is an Android app for playing [PuzzleScript](https://www.puzzlescript.net/) games: Sokoban-style block-pushing puzzles made by many authors. It is built for handhelds with a gamepad, and on dual-screen handhelds it puts a companion screen with a notebook on the second display. It is one app of the Twinport series.

**Sisyphus contains no games.** You download each game from its author's public link. The games belong to their authors.

![The Sisyphus start screen: downloaded games in a ruled table on a blue construction grid, the first row focused](docs/screenshots/launcher.png)

## Install and update

[![Get Sisyphus on Obtainium](docs/badge_obtainium.png)](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fapp%2F%257B%2522id%2522%253A%2522io.github.twinportgames.sisyphus%2522%252C%2522url%2522%253A%2522https%253A%252F%252Fgithub.com%252Ftwinportgames%252Ftwinport-sisyphus%2522%252C%2522author%2522%253A%2522twinportgames%2522%252C%2522name%2522%253A%2522Sisyphus%2522%252C%2522additionalSettings%2522%253A%2522%257B%255C%2522apkFilterRegEx%255C%2522%253A%255C%2522%255Etwinport%255C%255C%255C%255C-sisyphus-%255B0-9%255D%255B0-9.%255D%252A%255C%255C%255C%255C.apk%2524%255C%2522%257D%2522%257D)

Pick one; all three get the same signed APK from this repo's releases.

- **Obtainium (recommended):** Obtainium watches the releases and updates the app for you.
- **Recompa:** find Sisyphus in the Recompa catalog and install it there; Recompa keeps it up to date.
- **The APK:** download `twinport-sisyphus-<version>.apk` from the latest release and install it. Sisyphus then checks this repo for a new release once a day, on the start screen only, and offers it there. It checks that the download matches the published SHA-256 and is signed with the same key as the installed app before Android installs it. Your saves are kept.

The in-app check sends one anonymous request to GitHub, with no identifiers or analytics. It is off by default when Obtainium or Recompa installed the app, and you can turn it off in Settings. Installing an update needs Android's "install unknown apps" permission for Sisyphus, which you grant yourself the first time.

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
| South button (A on an Xbox-style pad) | Action (the game's "X") |
| East button (B) | Undo |
| North button (Y) | Restart level |
| Start, Select, Back | Open or close the pause menu (Resume, Restart level, Touch controls, Back to shelf) |
| Keyboard | Arrow keys, X, Z (undo), R (restart) |

Game controls stay on the same physical buttons whatever the labels say. **Button layout** (launcher Settings: Auto, Xbox, Nintendo) sets which button accepts in menus, the one printed A: south on an Xbox-style pad, east on a Nintendo-style pad. It also sets the labels shown in the controls list on the companion screen. Auto goes by the pad: the Retroid Pocket's own pad and Nintendo pads are read as Nintendo-style, anything else as Xbox-style. The Retroid Pocket's Controller-style tile doesn't change what Sisyphus sees; use this setting instead. Touch controls (launcher Settings or the pause menu) can be Auto, On or Off. Auto hides the on-screen Undo and Restart buttons while you use a gamepad and shows them again when you touch the screen.

## Companion screen

When a second display is present, Sisyphus shows a companion screen on it: the game's title and author on a plate in the game's own colours, the level number, large Undo and Restart buttons, a controls reference and the notebook. It shows only what the game itself shows. It is touch-only: the controller always drives the game. On a single-screen device the same panels sit in a slide-out drawer.

![Kettle by Stephen Lavelle on its first level: the game on the main display (left), and the companion on the second display (right) with the title, LEVEL 1, Undo and Restart, the controls and an empty notebook](docs/screenshots/kettle-side-by-side.png)

## Settings

At the bottom of the start screen:

- **FPS counter** (Off, On): shows the frame rate the player is drawn at, in the notebook's header on the companion screen.
- **Touch controls** (Auto, On, Off): see Controls.
- **Button layout** (Auto, Xbox, Nintendo): see Controls.
- **Boulder: shake, impact frames, sound, rumble**: the parts of the boulder's landing, each on or off. The chime at the flag goes with sound.
- **Automatic update check** (Off, On): looks for a new release once a day. Shows "Updates managed by ..." when Obtainium or Recompa installed the app.
- **Include test builds** (Off, On): also offers pre-releases.
- **Check for updates now:** checks right away, even with the automatic check off.

## The boulder

While the start screen or the gallery is open, the second display shows a boulder at the foot of a hill. Drag it up, or hold R1 on your controller. It is heavy and gets heavier the higher it goes, so a summit takes a few seconds of steady pushing, and when it reaches the flag your SUMMITS count goes up by one. Then it rolls back down, as it always does, and lands with a thud, a little shake and a short rumble. One must imagine Sisyphus happy.

## Notebook

Each game has its own notebook of pages, saved automatically. A page can hold a snapshot of the game screen, freehand drawing and text. Browse mode shows one page at a time with arrows to flip (or swipe), "+" to add a page, and a long-press menu to delete or move a page. Tap a page to edit it with WRITE, SHOT, DRAW, UNDO and DONE. A page is tagged with the level number only when the game is showing a level.

## Saves

Your game progress (kept by the PuzzleScript player), downloaded games and notebooks live in the app's private storage. They are removed if you uninstall the app, so export them first.

- **EXPORT SAVES** writes one zip file to a place you choose: your progress in every game, the list of downloaded games, and your notebooks.
- **IMPORT SAVES** reads that zip back, on the same device or a new one. It downloads the listed games again from their authors and restores your progress and notebooks.

## Credits

- [PuzzleScript](https://github.com/increpare/PuzzleScript) by Stephen Lavelle (increpare) and contributors, MIT licence. Sisyphus runs its standalone player, and its interface uses the PuzzleScript engine's own pixel font.
- "One must imagine Sisyphus happy" is from Albert Camus, *The Myth of Sisyphus* (1942).
- Every game is the work of its author, shown with attribution and a link to the source. The shelf includes games by Jonah Ostroff, Alan Hazelden, Tyler Glaiel, David Skinner, Joshua Minor, Stephen Lavelle, beekie, galactical, Rosden Shadow, CHz, wryandbeary and Ali Nikkhah. If you are an author and want a game removed from the shelf, open an issue.
- Third-party code inside the player and its licences: see `NOTICE`.
- The "Get it on Obtainium" badge (`docs/badge_obtainium.png`) is from [Obtainium](https://github.com/ImranR98/Obtainium) by ImranR98 and contributors, GPL-3.0, unmodified. Sisyphus is not affiliated with Obtainium.
- The launcher and gallery screenshots show Sisyphus's own screens; the game titles and authors listed in them are their authors'. The play screenshot shows the first level of [Kettle](https://github.com/increpare/PuzzleScript/blob/master/src/demo/kettle.txt) by Stephen Lavelle (increpare), which ships in the MIT-licensed PuzzleScript repository.

Sisyphus is not affiliated with PuzzleScript or any game author.

## Licence

MIT licence (`MIT`), copyright Twinport contributors. The text is in `LICENSE`, and `NOTICE` lists third-party code. The PuzzleScript player Sisyphus runs is MIT-licensed and keeps that licence.

## For developers

Build, release and device-test notes: `docs/DEVELOPMENT.md`, `RELEASING.md`.

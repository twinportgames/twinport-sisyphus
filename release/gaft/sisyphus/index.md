---
title: "Sisyphus"
description: "Offline PuzzleScript player with a companion screen: undo, restart, controls and a paged notebook on the second display."
date: "SUBMIT-DATE"
slug: "sisyphus"
category: "app"
project_page: "https://github.com/twinportgames/twinport-sisyphus"
tags:
  - notes
  - offline
  - controller
  - touch controls
---

## Description

Sisyphus is a dedicated Android app for PuzzleScript games (Sokoban-style block-pushing puzzles). It runs the official PuzzleScript player fully offline, with native gamepad controls. It comes with a shelf of 25 hand-picked games and can download any PuzzleScript game by gist ID or puzzlescript.net link. No games are bundled: each is fetched from its author's public gist and shown with attribution. Part of the Twinport series. Licence: MIT.

## Features

- One clean construction-grid look for every screen, set in PuzzleScript's own pixel font.
- Second screen during play: the game's title on a plate in its own colours, author and source, level number, big Undo and Restart buttons, a controls reference, and a paged notebook (top-screen snapshots, freehand ink, typed notes), one per game.
- On the start screen, the second screen holds a boulder: push it up the hill, count your summits, and watch it roll back down. One must imagine Sisyphus happy.
- Optional FPS counter (launcher Settings), shown in the notebook's header.
- The companion is touch-only; the controller always drives the game.
- Single-screen mode: the same panels sit in a slide-out drawer.
- Touch controls setting (Auto / On / Off): Auto hides the touch Undo and Restart buttons after gamepad input.
- No on-screen pause button: Start, Select or Back opens the menu.

## Setup guide

1. Install the APK from the project's Releases page.
2. Pick a game from the shelf, or paste a gist ID or puzzlescript.net link to download one (needs network once; play is offline afterwards).
3. Play: D-pad or left stick moves, A acts, B undoes, Y restarts, Start opens the menu.

## Tips

- The notebook is handy for long puzzles: tap SHOT to keep a snapshot of the level, then draw your plan on top.

## Known issues

- GitHub limits unauthenticated downloads to 60 per hour; if a download is refused, try again later.
- Tested on the Retroid Pocket Duo. AYN Thor reports are welcome.

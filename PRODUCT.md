# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
Owners of gamepad handhelds, especially dual-screen ones (Retroid Pocket Duo, AYN Thor), who like puzzle games and want an offline home for PuzzleScript games that they play with a controller, often in short sessions on the couch or in bed.

## Product Purpose
Sisyphus plays PuzzleScript games (Sokoban-style block-pushing puzzles by many authors) natively on Android handhelds. It downloads games from their authors' public gists, keeps them on the device, plays them offline, and remembers progress. On dual-screen devices it adds a companion screen with undo, restart, controls and a notebook for planning solutions. Success: a player picks up the handheld and is back in their puzzle within a couple of presses.

## Positioning
A dedicated PuzzleScript player built for controllers and two screens: native gamepad mapping, a companion screen that adopts each game's own palette, and a per-game notebook for working out solutions. No other PuzzleScript player is designed around handheld hardware.

## Operating Context
- Driven mainly with a D-pad and face buttons; touch also works. Every control must be reachable and visibly focused with the D-pad.
- Main screen 1920×1080 landscape; companion screen 1280×960 (Presentation display), touch-only by design.
- Games are fetched from GitHub gists (rate-limited to 60 requests/hour without an account) and from the puzzlescript.net gallery list.

## Capabilities and Constraints
- Launcher: downloaded games, a curated shelf of 25 games, gallery browser (143 games), download by gist ID or link, save export and import.
- Play screen: the official PuzzleScript player in a WebView; pause menu (Resume, Restart level, Touch controls, Back to shelf).
- Companion screen follows the running game's own palette and pixel scale and shows only what the game shows (Twinport ADR 0012); touch-only (ADR 0015). Launcher, gallery and pause menu are the app's own chrome.
- No game art or game scripts are bundled. Fonts only if OFL or similarly permissive, and credited in NOTICE.
- Native Android views written in Kotlin, no Compose; shared pixel widgets live in `core/`.

## Brand Commitments
- Name: Sisyphus, part of the Twinport series of Android apps.
- Games always shown with their author's name and a link to the source; the app says plainly that games belong to their authors.
- The current look (dark navy, cream monospace, notched pixel buttons) is not binding (user, 2026-12-20). The user wants it more visually appealing in a way that fits the puzzle aesthetic, not "cute".

## Evidence on Hand
- Duo screenshots of the current launcher and gallery: taken 2026-12-20, not committed.
- No testimonials, user counts or press exist; do not invent any.

## Product Principles
1. Back in the puzzle fast: downloaded games and progress come first, discovery second.
2. Controller first, touch welcome: focus is always visible and every action works from the pad.
3. The games are the authors': attribution is always visible and the app never pretends to own them.
4. Calm and focused: the chrome supports thinking about puzzles and never competes with the games.

## Accessibility & Inclusion
Readable at arm's length on a 5-inch-class handheld screen; focus states must not rely on colour alone.

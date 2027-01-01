<p align="center">
  <img src="docs/banner.png" alt="Nejma-Sudoku" width="100%">
</p>
<p align="center">
Offline, ad-free sudoku game, smart AI and a high-contrast theme.
</p>

<div align="center">

# ✴ Nejma Sudoku

**Eight-pointed calm.**
A Regular and Killer Sudoku for Android, dressed in Algerian zellij.

Offline · No ads · No accounts · Puzzles generated on your phone

![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF)
![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue)

<img src="docs/screenshots/courtyard-light.png" width="240" alt="Home screen, light theme">
<img src="docs/screenshots/game-regular-dark.png" width="240" alt="Regular game, dark theme">
<img src="docs/screenshots/game-killer.png" width="240" alt="Killer game">

</div>

## Why Nejma

*Nejma* (نجمة) means **star** in Arabic.

- **Killer mode is built in**, with dashed sum cages, a combinations helper and its own lessons.
- **The app is its own puzzle factory.** Puzzles are generated on the device, with no website or server.
- **Difficulty means technique.** Levels are graded by what you need to know to solve them, not by counting clues.
- **It teaches you.** Step-by-step hints, a puzzle analyzer and a 42-lesson Academy.
- **Your data stays on your phone.**

## 🎓 The Academy: learn it, don't just play it

Most Sudoku games, even well-known ones, hand you a grid and leave you to search the web when you get stuck. **Nejma teaches you inside the game.** You enjoy a puzzle far more when you understand it.

**42 lessons**, from your first single to forcing chains, plus a full Killer path. Every lesson has four steps:

1. **Explain** the idea in plain words.
2. **Watch** the cells that matter pulse on the board.
3. **Try** the move yourself.
4. **Quiz** to prove you've got it.

Enter through one Algerian door: the left wing opens **Regular** (35 lessons), the right wing opens **Killer** (7 lessons).

<img src="docs/screenshots/academy-door.png" width="240" alt="The Academy door">
<img src="docs/screenshots/academy-path.png" width="240" alt="Lesson path">
<img src="docs/screenshots/academy-lesson.png" width="240" alt="A lesson">

## Levels

Every Regular puzzle has exactly one solution and is solvable by logic, without guessing.

| Level | What a new puzzle asks of you |
|---|---|
| Gentle | Singles only, 32 clues |
| Crafted | At least 4 pair or locked-candidate steps |
| Intricate | At least one triple, quad or X-Wing, and 5 advanced steps |
| Masterful | At least 2 wing or fish steps, and 8 advanced steps |
| Legendary | At least 6 forcing chains |

Killer puzzles come in the same five levels, each with a single solution that the hint engine can reach.

## Playing

| | |
|---|---|
| <img src="docs/screenshots/notes-pad.png" width="240" alt="Notes mode with highlighted pad"> | <img src="docs/screenshots/hint.png" width="240" alt="Step-by-step hint"> |
| **Notes mode** lights up the candidates of the selected cell on the number pad. | **Hints** go from the area, to the technique, to the full step. |
| <img src="docs/screenshots/analyzer.png" width="240" alt="Puzzle analyzer"> | <img src="docs/screenshots/killer-combos.png" width="240" alt="Killer cage combinations"> |
| **Analyzer** shows which techniques a puzzle needs, and how often. | **Cage combinations** show what can fill a Killer cage. |

Swipe left or right to move between Courtyard, Academy, Wall and Workshop.

Also: undo and redo, three input methods, puzzle notes with a lit icon, pause, share, automatic saving, and an optional 3-mistake limit.

## Daily puzzle

One Regular puzzle per date, the same for that date every time. The level follows the day of the week. Missed days stay playable from the calendar.

<img src="docs/screenshots/daily-calendar.png" width="240" alt="Daily calendar">

## My Puzzles

Every puzzle you play or import, grouped by level.

- Filter by date, level and status, plus **With note**, **With mistakes** and **With hints**.
- Rename, reset, export or delete.
- **Import:** OpenSudoku `.xml`, `.sdm`, 81-character grids, and Killer cages (`12:r1c1,r1c2`). Puzzles without exactly one solution are refused.

<img src="docs/screenshots/my-puzzles.png" width="240" alt="My Puzzles with filters">

**Surprise me** picks a random Regular or Killer puzzle for you.

## The Wall, points and achievements

Solving unlocks **100 city tiles**. There are also 38 achievements, unlockable themes and tile styles.

| Level | Gentle | Crafted | Intricate | Masterful | Legendary |
|---|---|---|---|---|---|
| Base points | 100 | 180 | 280 | 420 | 600 |

- Each hint costs 20% of the base (never below 40%). No mistakes adds 10%.
- A daily solved on its day is worth ×1.5, and ×0.5 when caught up later.
- More than 3 mistakes (possible only with the limit off) halves the points.
- A puzzle pays once. A later clean solve adds what hints or mistakes cost you. Revealed solutions pay nothing.
- Tile *n* costs `200 + 20 × (n − 1)` lifetime points, 119,000 for the full Wall.

<img src="docs/screenshots/wall.png" width="240" alt="The Wall">

## Make it yours

- **Languages:** English, Français, العربية (right-to-left), Español. It follows your phone on first launch.
- **More languages coming soon:** Hindi, German, Italian, Chinese and others.
- **Themes:** light, dark, high contrast, and a mosaic background.
- **Digits:** Latin, Persian or Tifinagh.
- **Comfort:** full screen, reduced motion, haptics, sound, hidden timer.
- **Backup and restore** to a file.

<img src="docs/screenshots/settings.png" width="240" alt="Workshop settings">
<img src="docs/screenshots/arabic.png" width="240" alt="Arabic interface">

## 👁 Colour is not the only cue

- A wrong digit gets a **corner marker**, not just a red colour.
- Starting digits are **heavier** than the ones you enter.
- The **high-contrast theme** adds thicker lines and a dot under starting digits.

Designed with colour-blind players in mind. If something is still hard to tell apart for you, please open an issue.

## Privacy

Nejma works fully offline and asks only for the vibration permission. It has no ads, analytics or account. Android cloud backup is turned off, so uninstalling erases your data: use **Workshop → Data → Back up** first.

## Build it yourself

Requirements: JDK 17 and the Android SDK.

```bash
cd android
./gradlew assembleDebug
```

The debug build expects `android/debug.keystore`. Keep `android/.env.example` in place, the build reads it.

### Signed release with GitHub Actions

Add these repository secrets, then push:

| Secret | Value |
|---|---|
| `KEYSTORE_FILE` | Your keystore, base64-encoded |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

The APK appears under the workflow run's artifacts.

## Project layout

```
android/app/src/main/java/com/nejma/sudoku/
├── engine/      puzzle generator, solver, techniques, lessons
├── data/        saving, points, achievements
├── viewmodel/   game state
└── ui/          screens, zellij drawing, themes, translations
```

## Translations

Menus live in `res/values-*/strings.xml`. Text built in code and the lessons live in `ui/components/Translations*.kt`, one line per sentence: English, French, Spanish, Arabic. Corrections are welcome.

## Credits and license

Made by [Fouez Mahrouk](https://github.com/Fouez-Mahrouk). Fonts (Fraunces, Figtree, Noto Sans) are under the SIL Open Font License.

Nejma Sudoku is free software under the [GNU General Public License v3.0](LICENSE).

See also: [Dominoes](https://github.com/Fouez-Mahrouk/Dominoes), by the same author.
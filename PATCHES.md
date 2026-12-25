# Changes for the Asciiverse catalog

Decklike by Abstruse Paradox, https://gitlab.com/Absthistle/decklike, branch
`master` as of September 15, 2026 (commit 8970ab0, `master.a105`; upstream has
no other versions). Upstream's history is not here: it holds sounds whose
license does not allow passing them on. The first commit is upstream's source
without those.

- **Sounds**: `menu_navigate`, `menu_enter`, `invalid`, `invalid2` and
  `player_death` come from rawAmbience's Free Interface Sounds and may not be
  redistributed. Left out, with their license text; `asciiverse/sounds.py`
  (new) makes four short ones in their place (CC0; `invalid` was not used).
- **Always in the terminal** (`Game.java`, `LauncherTerminal.java`, new): on
  Windows upstream opens a window. There `decklike.exe` (`asciiverse/decklike.c`)
  holds the console and passes keys and window sizes to the game.
- **A new window size** no longer moves the whole picture up a row now and then
  (`SteadyTerminal.java`, new, `Game.java`): the game drew while Lanterna had the
  cursor in the far corner to measure the window.
- About shows the address instead of copying it, which needs a desktop, and the
  setting for the window's text size is gone (`StartScreen.java`,
  `ConfigScreen.java`, `AccessibilityConfigScreen.java`).
- **Files**: `entities.txt` and `VERSION` are read from the jar; an
  `entities.txt` in the current folder wins. The launcher starts the game in
  `$XDG_STATE_HOME/decklike` (Windows: `%LOCALAPPDATA%\decklike`), so saves,
  settings and the log are there.
- **Log**: errors only, in `decklike.log`, and nothing on the screen;
  `LOG_LEVEL=info` or `debug` for more (`Main.java`, `log4j2.properties`,
  `DebugSettings.java`). A crash gives the terminal back and says where the
  log is.
- **Processor time**: the game loop and the sound thread slept 100 ns and 1 ns
  at a time and kept two cores busy (`Game.java`, `AudioManager.java`).
- **Crashes**: `<` on the last floor, `l` on a floor without anybody left, and
  Enter or Up in an empty list of saves (`WorldScreen.java`, `MenuScreen.java`,
  `WorldSelectScreen.java`).
- The seed of a new game could not be typed: the code looked at the row above
  (`NewGameScreen.java`).
- `License/` is now `licenses/`: on Windows and macOS its name is the same as that
  of the file `LICENSE`, and a checkout there lost the file.
- `build.gradle`: a fixed version instead of a count of commits; the two data
  files go in the jar.
- `asciiverse/build.sh` (new): one jar with the libraries for every platform
  (of fastutil only the classes the game reaches, without JNA and the font),
  and per platform a folder with the launcher, the jar and a small Java runtime.
- `asciiverse/decklike.sh` (new): the launcher.
- **A package without Java**, `decklike-java.tar.gz` (`asciiverse/build.sh
  small`, `asciiverse/decklike-java.sh`, new): for Linux and macOS with a Java
  17 or newer.
- `asciiverse/THIRD-PARTY.md` (new), `LICENSE_OTHER`: what else is inside.
- `.github/workflows/asciiverse-release.yml` (new): builds the jar once and the
  archives for Linux (glibc), macOS and Windows, x86-64 and ARM64, plays each of
  them for a short while, and adds SHA256SUMS, on a `*-av.*` tag. Java comes from
  Amazon Corretto 25, and for Windows from Microsoft's build.
- `.github/workflows/asciiverse-smoke.yml`, `asciiverse/smoke-local.py` (new):
  hub's smoke test against this repo's own release.
- `.github/workflows/asciiverse-java.yml` (new): tests the package without Java.
- `asciiverse/check.py`, `asciiverse/play.py` (new): plays the game for a short
  while in a pseudo-terminal.
- `asciiverse/record-preview.sh`, `asciiverse/drive.py` (new): the preview.
- `asciiverse/decklike.toml`, `.md`, `.cast` (new): the catalog manifest, store
  page and preview.
- `CLAUDE.md`, `PATCHES.md`, `UPSTREAM.md` (new): notes.

# Decklike (Asciiverse packaging)

Abstruse Paradox's card roguelike (Java, Lanterna, AGPL-3.0), packaged for the
Asciiverse catalog (id and command `decklike`, kind `game`, genre `roguelike`).
Not our code: keep our changes small and separate, and list every one in
PATCHES.md.

- `upstream` is gitlab.com/Absthistle/decklike (branch `master`); ours is branch
  `asciiverse`, `origin` github.com/theasciiverse/decklike.
- **Never push upstream's history or its five rawAmbience sounds** (PATCHES.md).
  To update: take upstream's changes as a patch (`git diff 8970ab0
  upstream/master`), check new sounds and their license, commit.
- Build: `asciiverse/build.sh jar` (JDK 17), then `asciiverse/build.sh stage`
  (JDK 21 or newer); run `stage/decklike`.
- Test: `python3 asciiverse/check.py stage/decklike` (needs pyte). Upstream has
  no tests.
- Release: tag `v<date of upstream's source>-av.<n>` and push it.
- Saves and settings: `$XDG_STATE_HOME/decklike`. For scripted runs set HOME and
  XDG_STATE_HOME to a scratch folder in the same command, and mute the game with
  an `options.ini` there (`[audio]`, `master volume = 0`).
- Preview: `asciiverse/record-preview.sh stage`. Every tower is random: record a
  few and keep one with several floors.
- Catalog drafts: `asciiverse/decklike.toml` and `.md`, copied to hub.
- The recipe for Java titles is in LeTrain's PATCHES.md.

# For upstream

What could go back to
[Absthistle/decklike](https://gitlab.com/Absthistle/decklike).
Nothing has been sent; David decides.

1. The crashes: `<` on the last floor, `l` on an empty floor, Enter in an empty
   list of saves.
2. The seed cannot be typed (`NewGameScreen.java` checks row 1, it is row 2).
3. The busy loops in `Game.java` and `AudioManager.java`.
4. A crash in the terminal leaves the game running without a screen: the sound
   thread keeps Java alive.

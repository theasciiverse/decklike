# About

Decklike is a minimalistic roguelike featuring cards as a life and attack pool. The player must navigate and survive 12 procedurally-generated floors filled with various monsters, each with their own deck, and each ready to make sure you don't. The project is developed in java, using the Lanterna library with only characters present on code page 437.

![Window capture of the early game](readme_assets/DecklikeStart.png)

## Building/Starting the Game

To launch the game, the system must possess Java 17+. Furthermore, if the game is launched from a terminal (Windows OS not supported), it will run in that terminal.

### Simple Build (No JRE)

If building from source, as opposed to launching from a pre-built binary (such as from Itch), the build task only requires running `./gradlew build` (or `gradlew.bat build` on Windows) within the project directory. Be sure Java 17 is the active Java version.

After building the project, extract the .zip file under `./build/distributions/` into a directory of your choice, and launch either the .bat (Windows) or the unextended bash (Linux) file according to your operating system. If the game does *not* launch, ensure your Java version and Java paths are correct; otherwise review and possibly upload the `decklike.log` file if a solution cannot be inferred.

### Full Build (With JRE)

Building for proper distribution requires installing JDK 17 for Windows and Linux distributions, such as from https://adoptium.net/temurin/releases?version=17 . The compressed files should be placed in `./packr/jdk` and named `temurin-17-linux-x64.tar.gz` and `temurin-17-windows-x64.zip` for Linux and Windows respectively. To compile and append the custom JRE, perform the `./gradlew packrAll` (Linux) or `./gradlew.bat packrAll` (Windows) command in the main directory.

Upon concluding the build, directories for both Linux and Windows should be under `./build/install`.

## How To Play

Decklike is solely accessible through keyboard. Check out this handy list of controls, or press `?` to see a menu detailing them in-game!

### Basic Controls

- Movement is performed through numpad or arrow keys, with `<` for climbing stairs.
- Playing cards may be done with the `f` key once an enemy enters maximum range.
  - Maximum range is determined by highest suit, 1-4. Hearts (♥) and spades (♠) are the lowest; clubs (♣) and diamonds (♦) are the highest.
- Look mode (`l`) disconnects the focus from the player. They may freely browse the decks of all entities on the current layer. To exit look mode, press `Escape` or the same key used to enter it.
- Jesters are playing differently, and have a special use case as a wildcard. Pressing `j` will immediately transfer all cards in the discard pile back to your inventory, consuming the jester.
  - All cards you consume by attacking, along with the last cards you lost, are stored in the discard pile. But be wary: if you're attacked again, the pile is reset!
- Wait out a turn with `5`, or `,` to wait continuously until something shows up to kill you. 
- `ESC` under normal circumstances (not in any special mode) will access a screen allowing the player to edit configurations or close the session.
- `?` will show all available keybinds under the current menu. `[` and `]` scroll this menu. Remember this if nothing else!

### Mechanics

So, you've picked out a neat-sounding class, and wonder what you're going to do with a bunch of cards? Throw them at things, of course!

#### Infobox

To start with, you can see the map, and the player info. The first line details that we're viewing the player, alongside the protected cards (the three 'best' cards in your deck, plus any jesters you have). 

The second line is a quick indicator of how many cards you have, compared to how many cards can be restored with a jester.

The third line onwards, until DISCARD, tells you what cards are in your deck. This is your life pool. It's also your attack pool! Let's explain:

- The number before the suit is the damage, or how many cards will be removed from the enemy when played.
- The suit itself is the range. 
- If this format is uncomfortable, you can always change the range format in settings, either to letter, or forget the gimmick entirely and settle with displaying numeric ranges. I find suits easiest to read once I adjusted.
- Jesters may look a little special, either as a double-exclamation or '0J.' These are wildcards that can be used to restore everything from the discard pile, and do not cost a turn. Press `j`!

Your card inventory grows in three ways:

- The killing blow against a monster will grant you all the cards it had remaining. For this reason, it's often recommended to land as much damage as possible on the last play!
- You found treasure! Indicated with `~` on the map!
- You used a jester, or sacrificed cards to gain a jester.

Finally, the fourth section details what cards have been discarded. This pool grows whenever you play a card, but if you're attacked, the pile immediately resets to whatever cards you lost in that attack. So consider stocking up for jester efficiency a risk-vs-reward play.

#### Combat

To start with, you're probably surrounded with bats, rats, and ants. Use look mode to examine their decks with `l`, then `ESC` to leave. Now that you know what you're getting into, either let them come to you, or you can march up to them, until one or both of you is in range. Once you're *in* range, there are multiple approaches, the viability of each differing foe-to-foe.

- The player always receives attack advantage; let heart-bearers move to you before taking them out without a scratch.
- Enemies select cards *always* prioritizing the current range. If they lack a card for this specific range, they will use any applicable card randomly. So, if an enemy has a powerful pip of spades, for example, it might be better to force yourself in range of their 1 of hearts to soften the hit before landing your own killing blow.
- If loot is particularly dull, but you nevertheless want to rid yourself of a creature, enemies with only one card remaining will become permanently neutral, moving randomly.
- Some enemies have their own jester cards! They are not wise, and will consume them immediately, but this does mean you should reserve your heavier cards for after they're gone.
- When you're ready, press `f` and type the value of a card you have. For example, `2h` for a 2 of hearts.

Want to leave a combat? There are options for that too!

- Monsters which have no sight of you will immediately drop hostility, and begin to move randomly.
- Monsters always track with a range of 5; leave this range, and they will leave you.
- Break line of sight! If you can't see them, they can't see you. Of course, you can still see them.
- Enemies in range and with line of sight to you will be tinted magenta. They will track you down!

#### Everything Else

You might occasionally stumble across treasure. Walking on these tiles will award you with a random pool of cards, and are generally worthwhile!

Shrines of Chaos also appear, periodically, offering a boon in exchange for pips. If you have spare, the jester received in return might prove worthwhile.

Do not underestimate the Dragor.

![Window capture of the final floor](readme_assets/Dragor.png)
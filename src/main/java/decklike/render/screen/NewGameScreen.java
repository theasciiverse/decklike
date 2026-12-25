package decklike.render.screen;

import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.TextUtil;
import decklike.data.FileUtil;
import decklike.entity.PlayerClass;
import decklike.option.RangeFormat;
import decklike.world.World;
import decklike.world.WorldModifier;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NewGameScreen extends MenuScreen {
    String name;
    public String seed = "";
    public PlayerClass start = PlayerClass.BRAWLER;
    public final Set<WorldModifier> modifiers = new HashSet<>();

    protected boolean startLoading = false;
    protected boolean loading = false;

    public NewGameScreen(GameScreen returnScreen, Game game, Screen window) {
        super(returnScreen, game, window, List.of(
                new MenuOption("menu.new_game", (option, game2, window2, screen) -> {
                    NewGameScreen cScreen = ((NewGameScreen)screen);

                    cScreen.startLoading = true;
                }),
                new MenuOption("player.start", (option, game2, window2, screen) -> {
                    NewGameScreen cScreen = ((NewGameScreen)screen);
                    int modeInc = cScreen.start.ordinal()+1;
                    if(modeInc > PlayerClass.values().length-1) {modeInc = 0;}
                    cScreen.start = PlayerClass.values()[modeInc];
                }),
                new MenuOption("menu.world.setting.seed", (option, game2, window2, screen) -> {
                    NewGameScreen cScreen = ((NewGameScreen)screen);
                    cScreen.typing = !cScreen.typing;
                })
        ));
        name = TextUtil.randomSyllables(TextUtil.parseSeed(seed), 4, 17);
    }

    protected void generateWorld() {
        startLoading = false;
        loading = false;

        int i = 0;
        while(new File(FileUtil.saveDir+"/"+name+(i == 0 ? "" : "_"+i)).exists()) {
            i++;
        }
        game.session = new World(name+(i == 0 ? "" : "_"+i), TextUtil.parseSeed(seed.isEmpty() ? name
                : seed), start, modifiers);
        //TODO Pool cube limit should be customizable, up to 500 cubes in a game. Not yet, though; not enough cubes exist.
        game.currentScreen = new WorldScreen(game, window, game.session);
    }

    @Override
    public void display(TextGraphics textG) {
        super.display(textG);

        List<String> sStrings = new ArrayList<>();
        TextColor.ANSI defaultForeground = TextColor.ANSI.WHITE_BRIGHT;
        textG.setForegroundColor(defaultForeground).setBackgroundColor(backColour);

        sStrings.add(name);
        sStrings.add(TextUtil.translate(start.translationKey));
        sStrings.add(seed);

        short index = 0; //The first two entries are empty, so we start on the third.
        while(index < sStrings.size()) {
            writeNewValue(textG, options.get(index), sStrings.get(index));
            index++;
        }

        textG.setForegroundColor(defaultForeground); //Reset colour.

        if(startLoading) {
            if(loading) { //We need to call loading only after the loading indicator has rendered.
                generateWorld();
            } else {
                loading = true;
            }
        }
    }

    @Override
    protected void displayExtra(TextGraphics textG) {
        if(startLoading) {
            currentTooltip = "menu.world.loading";
        }
        super.displayExtra(textG);
    }

    //Need to override so cards can have colours.
    @Override
    protected byte writeNewValue(TextGraphics textG, MenuOption key, String toWrite) {
        int indexOfOption = options.indexOf(key);
        if(indexOfOption != 1) {
            return super.writeNewValue(textG, key, toWrite);
        } else {
            int displayedIndex = indexOfOption-scroll+boxStartY;
            if(displayedIndex > boxHeight) {
                return 1;
            } else if(displayedIndex < boxStartY) {
                return -1;
            } else {
                int toWriteLength = toWrite.length();
                int keyLength = TextUtil.translate(key.text).length();

                int i = 0;
                for(char c : toWrite.toCharArray()) {
                    textG.setForegroundColor(RangeFormat.colourCharacter(c, TextColor.ANSI.WHITE_BRIGHT));
                    textG.setCharacter(boxStartX+boxLength-toWriteLength+i, displayedIndex, c);

                    i++;
                }

                if(!toWrite.isBlank()) {
                    fillBlankSpaceInIndexWithDots(textG, indexOfOption, keyLength, toWriteLength);
                }
                return 0;
            }
        }
    }

    @Override
    public void handleInput() throws IOException {
        super.handleInput();

        if(keyStroke != null) {
            if(keyStroke.getCharacter() != null) {
                if(keyStroke.getKeyType() == KeyType.Character && typing) {
                    if(cursorIndex == 2) { //Typing seed.
                        seed += keyStroke.getCharacter();
                        name = TextUtil.randomSyllables(TextUtil.parseSeed(seed), 4, 17);
                    }
                }
            }
            if(keyStroke.getKeyType() == KeyType.Backspace && typing) {
                if(cursorIndex == 2 && !seed.isEmpty()) {
                    seed = seed.substring(0, seed.length()-1);
                    name = TextUtil.randomSyllables(TextUtil.parseSeed(seed), 4, 17);
                }
            }
        }
    }

    protected void toggleModifier(WorldModifier mod) {
        if(modifiers.contains(mod)) {
            modifiers.remove(mod);
        } else {
            modifiers.add(mod);
        }
    }
}

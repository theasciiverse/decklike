package decklike.render.screen;

import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.TextUtil;
import decklike.option.RangeFormat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ConfigScreen extends BaseConfigScreen {
    boolean confirmResetDefault = false;

    public ConfigScreen(GameScreen returnScreen, Game game, Screen window) {
        super(returnScreen, game, window, List.of(
                new MenuOption("menu.setting.accessibility", (option, game2, window2, screen) -> {
                    try {
                        game2.getSettings().save();
                    } catch(IOException e) {
                        throw new RuntimeException(e);
                    }
                    game2.currentScreen = new AccessibilityConfigScreen(screen, game2, window2);
                }),
                new MenuOption("menu.setting.keys", (option, game2, window2, screen) -> {
                    try {
                        game2.getSettings().save();
                    } catch(IOException e) {
                        throw new RuntimeException(e);
                    }
                    game2.currentScreen = new KeyConfigScreen(screen, game2, window2);
                }),
                new MenuOption("menu.setting.audio", (option, game2, window2, screen) -> {
                    try {
                        game2.getSettings().save();
                    } catch(IOException e) {
                        throw new RuntimeException(e);
                    }
                    game2.currentScreen = new AudioConfigScreen(screen, game2, window2);
                }),
                new MenuOption("menu.setting.range_format", (option, game2, window2, screen) -> {
                    RangeFormat[] modes = RangeFormat.values();
                    int maxOrdinal = modes.length-1;
                    int currentOrdinal = game2.getSettings().rangeFormat.ordinal();
                    currentOrdinal++;
                    if(currentOrdinal > maxOrdinal) {currentOrdinal = 0;}
                    game2.getSettings().rangeFormat = modes[currentOrdinal];
                }),
                new MenuOption("menu.setting.dot_empty", (option, game2, window2, screen) -> {
                    game2.getSettings().dotEmpty = !game2.getSettings().dotEmpty;
                }),
                new MenuOption("menu.setting.default_all", (option, game2, window2, screen) -> {
                    ConfigScreen thisScreen = (ConfigScreen)screen;
                    if(thisScreen.confirmResetDefault) {
                        try {
                            thisScreen.settings.reset();
                            thisScreen.confirmResetDefault = false;
                        } catch(IOException e) {
                            throw new RuntimeException(e);
                        }
                    } else {thisScreen.confirmResetDefault = true;}
                })
        ));
    }

    @Override
    public void display(TextGraphics textG) { //Display current selection for each setting.
        super.display(textG);
        List<String> sStrings = new ArrayList<>();

        sStrings.add(TextUtil.translate(settings.rangeFormat.translationKey));
        sStrings.add(TextUtil.translate("word." + settings.dotEmpty));
        sStrings.add(confirmResetDefault ? TextUtil.translate("menu.confirm_enter") : "");

        short start = 3; //The first few entries are empty, so we start later.
        short index = 0;
        while(index < sStrings.size()) {
            if(writeNewValue(textG, options.get(index+start), sStrings.get(index))==1) {break;}
            index++;
        }
    }

    @Override
    public void handleInput() throws IOException {
        super.handleInput();
        if(keyStroke != null && keyStroke.getKeyType() == KeyType.Escape) {
            game.getSettings().save();
        } else if(keyStroke != null && keyStroke.getKeyType() != KeyType.Enter) {
            confirmResetDefault = false;
        }
    }
}

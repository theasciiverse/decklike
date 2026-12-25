package decklike.render.screen;

import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.MathUtil;
import decklike.TextUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AccessibilityConfigScreen extends BaseConfigScreen {
    public AccessibilityConfigScreen(GameScreen returnScreen, Game game, Screen window) {
        super(returnScreen, game, window, List.of(
                new MenuOption("menu.setting.text_size_restart", (option, game2, window2, screen) -> {
                    game2.getSettings().textSize += 2;
                    if(game2.getSettings().textSize > 60) {game2.getSettings().textSize = 28;}
                })
        ));
    }

    @Override
    public void display(TextGraphics textG) { //Display current selection for each setting.
        super.display(textG);
        List<String> sStrings = new ArrayList<>();

        sStrings.add(String.valueOf(settings.textSize));


        short index = 0; //The first two entries are empty, so we start on the third.
        while(index < sStrings.size()) {
            if(writeNewValue(textG, options.get(index), sStrings.get(index)) == 1) {break;}
            index++;
        }
    }

    @Override
    public void handleInput() throws IOException {
        super.handleInput();
        if(keyStroke != null && keyStroke.getKeyType() == KeyType.Escape) {
            game.getSettings().save();
        }
    }
}

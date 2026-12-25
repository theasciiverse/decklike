package decklike.render.screen;

import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AudioConfigScreen extends BaseConfigScreen {
    public AudioConfigScreen(GameScreen returnScreen, Game game, Screen window) {
        super(returnScreen, game, window, List.of(
                new MenuOption("menu.setting.master_volume", (option, game2, window2, screen) -> {
                    game2.getSettings().masterVolume--;
                    if(game2.getSettings().masterVolume < 0) {game2.getSettings().masterVolume = 10;}
                }),
                new MenuOption("menu.setting.menu_volume", (option, game2, window2, screen) -> {
                    game2.getSettings().menuVolume--;
                    if(game2.getSettings().menuVolume < 0) {game2.getSettings().menuVolume = 10;}
                }),
                new MenuOption("menu.setting.misc_volume", (option, game2, window2, screen) -> {
                    game2.getSettings().miscVolume--;
                    if(game2.getSettings().miscVolume < 0) {game2.getSettings().miscVolume = 10;}
                })

        ));
    }

    @Override
    public void display(TextGraphics textG) { //Display current selection for each setting.
        super.display(textG);
        List<String> sStrings = new ArrayList<>();

        sStrings.add(String.valueOf(settings.masterVolume));
        sStrings.add(String.valueOf(settings.menuVolume));
        sStrings.add(String.valueOf(settings.miscVolume));

        short index = 0;
        while(index < sStrings.size()) {
            if(writeNewValue(textG, options.get(index), sStrings.get(index))==1) {break;}
            index++;
        }
    }

    @Override
    public void handleInput() throws IOException {
        super.handleInput();
        if(keyStroke != null && keyStroke.getKeyType() == KeyType.Escape) {
            settings.save();
        }
    }
}

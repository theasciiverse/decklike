package decklike.render.screen;

import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.option.GameSettings;

import java.io.IOException;
import java.util.List;

public abstract class BaseConfigScreen extends MenuScreen {
    protected GameSettings settings;

    public BaseConfigScreen(GameScreen returnScreen, Game game, Screen window, List<MenuOption> configOptions) {
        super(returnScreen, game, window, configOptions);
        settings = game.getSettings();
    }

    @Override
    public void handleInput() throws IOException {
        super.handleInput();
        if(keyStroke != null && keyStroke.getKeyType() == KeyType.Escape) {
            game.getSettings().save();
        }
    }
}

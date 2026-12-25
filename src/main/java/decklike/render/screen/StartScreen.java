package decklike.render.screen;

import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.TextUtil;
import decklike.option.GameSettings;

import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.util.List;

public final class StartScreen extends MenuScreen {
    boolean firstMenu = game.getSettings().firstLaunch; //Persistent state for ENTER presses that do not remove the player from the menu.

    public StartScreen(GameScreen returnScreen, Game game, Screen window) {
        super(returnScreen, game, window, List.of(
                new MenuOption("menu.new_game", (option, game2, window2, screen) -> {
                    StartScreen cScreen = ((StartScreen)screen);
                    game2.currentScreen = new NewGameScreen(screen, game2, window2);
                }),
                new MenuOption("menu.load_game", (option, game2, window2, screen) -> {
                    game2.currentScreen = new WorldSelectScreen(screen, game2, window2);
                }),
                new MenuOption("menu.setting", (option, game2, window2, screen) ->
                        game2.currentScreen = new ConfigScreen(screen, game2, window2)),
                new MenuOption("menu.about", (option, game2, window2, screen) -> {
                    Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
                    clipboard.setContents(new StringSelection("https://gitlab.com/Absthistle/decklike"), null);
                }),
                new MenuOption("menu.quit", (option, game2, window2, screen) ->
                        game2.quit())
        ));
    }

    public void display(TextGraphics textG) {
        super.display(textG);
    }

    @Override
    protected void doCancelKeyThings() {
        game.quit();
    }

    @Override
    protected void displayExtra(TextGraphics textG) {
        super.displayExtra(textG);
        if(game.getSettings().firstLaunch) {
            textG.putString(0, boxHeight+2, TextUtil.translate("menu.how_to_navigate"));
        }
    }

    @Override
    public void handleInput() throws IOException {
        int prevIndex = cursorIndex;
        super.handleInput();

        if(keyStroke != null) {
            if(keyStroke.getKeyType() == KeyType.Escape) {
                doCancelKeyThings();
            } else if(keyStroke.getKeyType() == KeyType.Enter) {
                //Once player has confirmed they know how to navigate menus, toggle the firstLaunch, aka tutorial glow/nav popup variable.
                GameSettings settings = game.getSettings();
                if(settings.firstLaunch) {
                    game.getSettings().firstLaunch = false;
                    settings.save();
                    //The tutorial glow may persist after menu-ing, but will dissipate on game exit for sure (intentional).
                }
            } else if(keyStroke.getCharacter() != null) {
                if(keyStroke.getCharacter()==game.getSettings().keys.auxCancel) {
                    doCancelKeyThings();
                }
            }
        }
    }
}

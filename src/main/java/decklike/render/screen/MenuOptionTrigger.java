package decklike.render.screen;

import com.googlecode.lanterna.screen.Screen;
import decklike.Game;

public interface MenuOptionTrigger {
    void onTrigger(MenuScreen.MenuOption option, Game game, Screen window, MenuScreen screen);
}

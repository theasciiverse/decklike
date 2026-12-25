package decklike.render.screen;

public interface MenuOptionPrerequisite {
    boolean isMet(MenuScreen parentScreen, MenuScreen.MenuOption option, MenuScreen.MenuOption prereqOption);
}

package decklike.assets;

import java.util.ResourceBundle;

public enum Language {
    EN_GB(ResourceBundle.getBundle("decklike/assets/lang/locale_en"));
    public final ResourceBundle bundle;

    Language(ResourceBundle path) {this.bundle = path;}
}

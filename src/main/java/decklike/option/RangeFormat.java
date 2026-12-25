package decklike.option;

import com.googlecode.lanterna.TextColor;

public enum RangeFormat {
    SUIT("menu.setting.range_format.suit", s -> switch(s) {
        case 0 -> "‼";
        case 1 -> "♥";
        case 2 -> "♠";
        case 3 -> "♣";
        case 4 -> "♦";
        default -> "?";
    }, s -> switch(s) {
        case 0 -> TextColor.ANSI.BLUE_BRIGHT;
        case 1, 4 -> TextColor.ANSI.RED_BRIGHT;
        default -> TextColor.ANSI.WHITE_BRIGHT;
    }),
    RANGE("menu.setting.range_format.range", s -> switch(s) {
        case 0 -> "‼";
        case 1 -> "|1";
        case 2 -> "|2";
        case 3 -> "|3";
        case 4 -> "|4";
        default -> "|" + s;
    }, s -> TextColor.ANSI.WHITE_BRIGHT),
    LETTER("menu.setting.range_format.letter", s -> switch(s) {
        case 0 -> "J";
        case 1 -> "H";
        case 2 -> "S";
        case 3 -> "C";
        case 4 -> "D";
        default -> "?";
    }, s -> switch(s) {
        case 0 -> TextColor.ANSI.BLUE_BRIGHT;
        case 1, 4 -> TextColor.ANSI.RED_BRIGHT;
        default -> TextColor.ANSI.WHITE_BRIGHT;
    });

    public final String translationKey;
    /** The method by which to convert an int suit to the chosen type. */
    private final Translator translator;
    private final Painter painter;

    RangeFormat(String translationKey, Translator translator, Painter painter) {
        this.translationKey = translationKey;
        this.translator = translator;
        this.painter = painter;
    }

    public static TextColor.ANSI colourCharacter(char c, TextColor.ANSI defaultColour) {
        int suit = switch(c) {
            case '‼' -> 0;
            case '♥' -> 1;
            case '♠' -> 2;
            case '♣' -> 3;
            case '♦' -> 4;
            default -> -1;
        };
        return suit == -1 ? defaultColour : SUIT.painter.paint(suit);
    }

    public TextColor.ANSI colour(int suit) {
        return painter.paint(suit);
    }

    public String translate(int suit) {
        return translator.translate(suit);
    }

    public interface Translator {String translate(int suit);}
    public interface Painter{TextColor.ANSI paint(int suit);}
}
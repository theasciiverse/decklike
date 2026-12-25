package decklike;

import com.googlecode.lanterna.TextColor;

public class ColourUtil {
    public static TextColor lightlyFadeColour(TextColor colour) {
        return new TextColor.RGB((int)(colour.getRed()*0.7), (int)(colour.getGreen()*0.7), (int)(colour.getBlue()*0.7));
    }

    public static TextColor fadeColour(TextColor colour) {
        return new TextColor.RGB(colour.getRed()/2, colour.getGreen()/2, colour.getBlue()/2);
    }

    public static TextColor heavyFadeColour(TextColor colour) {
        return new TextColor.RGB((int)(colour.getRed()*0.33), (int)(colour.getGreen()*0.33), (int)(colour.getBlue()*0.33));
    }
}

package decklike.entity;

import decklike.Game;
import decklike.option.RangeFormat;
import org.checkerframework.checker.nullness.qual.NonNull;

/** A card. Jesters take a value of 0 for both pips and suits. **/
public record Card(int pip, int suit) {
    public static int suitFromLetter(char suit) {
        return switch(suit) {
            case 'h', 'H' -> 1;
            case 's', 'S' -> 2;
            case 'c', 'C' -> 3;
            case 'd', 'D' -> 4;
            default -> -1;
        };
    }

    @Override
    public @NonNull String toString() {
        Game game = Game.getInstance();
        if(game == null || Game.getInstance().getSettings() == null) {
            return pip() + "|" + suit();
        } else {
            return pip() + game.getSettings().rangeFormat.translate(suit());
        }
    }

    public @NonNull String toString(RangeFormat format) {
        return pip() + format.translate(suit());
    }

    public static Card fromString(String cardStr) {
        if(cardStr.equals("!!") || cardStr.equalsIgnoreCase("0J")) { //Return jesters.
            return new Card(0, 0);
        } else if(cardStr.length() < 2) {return new Card(0, -1);}
        int pip;
        try {
            pip = Integer.parseInt(cardStr.substring(0, cardStr.length()-1));
        } catch(NumberFormatException e) {
            pip = 0;
        }
        int suit = Card.suitFromLetter(cardStr.charAt(cardStr.length()-1));

        return new Card(pip, suit);
    }

    @Override
    public boolean equals(Object o) {
        if(o instanceof Card other) {
            return pip() == other.pip() && suit() == other.suit();
        }
        return false;
    }
}

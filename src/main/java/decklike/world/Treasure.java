package decklike.world;

import decklike.entity.Card;
import org.apache.commons.rng.RestorableUniformRandomProvider;

import java.util.ArrayList;
import java.util.List;

public record Treasure(List<Card> cards, int pos) {
    public static List<Card> randomTreasure(RestorableUniformRandomProvider rand, int score) {
        int val = 0;
        int pip;
        int suit;
        int remain;
        List<Card> cards = new ArrayList<>();
        while(val < score) {
            remain = score-val;
            suit =
                    (int)Math.min(remain, Math.round((rand.nextInt(1,5) + rand.nextInt(1, 5))/2.0));
            pip = Math.min(12, remain / suit); //Max pip
            pip = rand.nextInt(1, pip+1);
            cards.add(new Card(pip, suit));
            val += pip*suit;
        }

        return cards;
    }
}

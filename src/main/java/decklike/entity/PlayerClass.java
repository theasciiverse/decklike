package decklike.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public enum PlayerClass {
    BRAWLER("player.start.brawler",
            new Card(1, 2),
            new Card(1, 2),
            new Card(4, 1),
            new Card(3, 1),
            new Card(3, 1),
            new Card(2, 1),
            new Card(2, 1),
            new Card(2, 1),
            new Card(1, 1),
            new Card(1, 1),
            new Card(1, 1)
    ),
    ASSASSIN("player.start.assassin",
            new Card(4, 4),
            new Card(4, 4),
            new Card(2, 2),
            new Card(2, 2),
            new Card(5, 1),
            new Card(2, 1),
            new Card(1, 1)
    ),
    ALCHEMIST("player.start.alchemist",
            new Card(3, 3),
            new Card(3, 3),
            new Card(2, 3),
            new Card(2, 2),
            new Card(2, 2),
            new Card(1, 2),
            new Card(2, 1),
            new Card(1, 1)
    ),
    ILLUSIONIST("player.start.illusionist",
            new Card(0, 0),
            new Card(2, 2),
            new Card(2, 2),
            new Card(2, 1),
            new Card(1, 1)
    )
    ;

    public final String translationKey;
    public final List<Card> startingCards;

    PlayerClass(String translationKey, Card... cards) {
        this.translationKey = translationKey;
        this.startingCards = new ArrayList<>(Arrays.stream(cards).toList());

        //All classes start with at least 1 jester.
        this.startingCards.add(0, new Card(0, 0));
    }
}

package decklike.entity;

import decklike.Game;
import decklike.assets.AudioType;
import org.apache.commons.rng.RestorableUniformRandomProvider;

import java.util.*;

public class Player extends Entity {
    public List<Card> jesterRestored = new ArrayList<>();
    /** Generally for testing purposes. **/
    public Player(Card... inventory) {
        super("player", "@", inventory);
    }

    public Player(PlayerClass start) {
        super("player", "@", start.startingCards);
    }

    public Player(PlayerClass start, int x, int y, int z) {
        super("player","@", new ArrayList<>(start.startingCards));
        this.x = x;
        this.y = y;
        this.z = z;

        this.jesterRestored.addAll(inventory);
    }

    @Override
    public List<Card> damage(RestorableUniformRandomProvider rand, int damage) {
        List<Card> culled = new ArrayList<>();
        if(damage >= inventory.size()) { //If damage is greater than or equal to size, die immediately. Player can return by jester afterwards.
            living = false;
            culled.addAll(inventory);
            inventory.clear();
            Game.getInstance().getAudioManager().queueSound("player_death.wav", AudioType.MISC);

            return culled;
        }

        List<Card> sortedBest = determineProtected();

        int att;
        boolean jesterLost = false;
        for(int i = 0; i < damage; i++) {
            att = 0;
            while(att < 1000) {
                att++;
                Card randomCard = inventory.get(rand.nextInt(inventory.size()));
                if(att > 800) { //Failsafe: start removing bests.
                    if(sortedBest.get(0).equals(new Card(0, 0))) {
                        jesterLost = true;
                    }
                    culled.add(sortedBest.get(0));
                    inventory.remove(sortedBest.get(0));
                    if(!inventory.contains(sortedBest.get(0))) {
                        sortedBest.remove(0);
                    }
                    break;
                } else if(sortedBest.contains(randomCard)) {
                    continue;
                } else {
                    culled.add(randomCard);
                    inventory.remove(randomCard);
                    break;
                }
            }
        }

        if(jesterLost) { //If a jester is going to be lost anyway, it should be used automatically.
            culled.clear();
            culled.add(new Card(0, 0));
            inventory.clear();
            jesterRestored.remove(new Card(0, 0));
            inventory.addAll(jesterRestored);
        }

        Game.getInstance().getAudioManager().queueSound("player_alert.wav", AudioType.MISC);
        return culled;
    }

    public List<Card> determineProtected() {
        //Determine protected cards.
        int bestLimit = 3;
        LinkedHashSet<Card> best = new LinkedHashSet<>();
        int score;
        int bScore;
        int bLowestScore = -1;
        Card toReplace;
        for(Card card : inventory) {
            score = card.pip()*card.suit();
            if(best.size() != bestLimit) {
                best.add(card);
                bLowestScore = Math.min(score, bLowestScore == -1 ? score : bLowestScore);
            } else if(score > bLowestScore) {
                toReplace = null;
                for(Card bCard : best) {
                    bScore = bCard.pip()*bCard.suit();
                    if(bScore == bLowestScore) { //Only replace the best card with the lowest score.
                        toReplace = bCard;
                    }
                }
                if(toReplace != null && best.stream().noneMatch(b -> b.suit() == card.suit() && b.pip()==card.pip())) {
                    best.remove(toReplace);
                    best.add(card);
                    bLowestScore = best.stream().mapToInt(c -> c.suit()*c.pip()).min().getAsInt();
                }
            }
        }

        List<Card> sortedBest = new ArrayList<>(best.stream().sorted(Comparator.comparingInt(c -> c.suit()*c.pip())).toList());
        while(sortedBest.contains(new Card(0, 0))) {sortedBest.remove(new Card(0, 0));} //Remove all jesters from the frontline.
        if(inventory.contains(new Card(0, 0))) {sortedBest.add(new Card(0, 0));} //Always prioritize jesters.

        return sortedBest;
    }
}

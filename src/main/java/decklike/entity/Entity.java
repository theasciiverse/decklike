package decklike.entity;

import decklike.Game;
import decklike.assets.AudioType;
import org.apache.commons.rng.RestorableUniformRandomProvider;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Entity {
    public final String tile;
    public final String id;
    public final List<Card> inventory;

    public int x,y,z;
    public boolean living = true;

    public Entity(String id, String tile, List<Card> inventory) {
        this.tile = tile;
        this.id = id;
        this.inventory = inventory;
    }

    public Entity(String id, String tile, Card... inventory) {
        this(id, tile, new ArrayList<>(Arrays.stream(inventory).toList()));
    }

    //Special entities may want to override this generic AI.
    public List<Card> damage(RestorableUniformRandomProvider rand, int damage) {
        //Ignore damage if a jester is present.
        Card jester = new Card(0, 0);
        if(inventory.remove(jester)) {return new ArrayList<>(List.of(jester));}

        List<Card> culled = new ArrayList<>();
        if(damage >= inventory.size()) { //If damage is greater than or equal to size, die immediately.
            living = false;
            culled.addAll(inventory);
            inventory.clear();

            Game.getInstance().getAudioManager().queueSound("destroy.wav", AudioType.MISC);
            return culled;
        } else {
            //Remove random cards according to damage.
            for(int i = 0; i < damage; i++) {
                Card randomCard = inventory.get(rand.nextInt(inventory.size()));
                culled.add(randomCard);
                inventory.remove(randomCard);
            }
        }

        return culled;
    }
}

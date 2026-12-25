package decklike.world.gen;

import org.apache.commons.rng.RestorableUniformRandomProvider;

/** Creates a box assuming startX and startY as bottom left, and duration as length and height. */
public class SafeGen extends MapGen {
    public SafeGen(RestorableUniformRandomProvider random, int xBound, int yBound, int startX, int startY, int duration) {
        super(random, xBound, yBound, startX, startY, duration);
    }

    @Override
    protected boolean advance() {
        return false;
    }

    @Override
    public SafeGen generate() {
        for(int y = startY; y < startY+duration; y++) {
            if(y >= yBound) {break;}
            else if(y < 0) {continue;}

            for(int x = startX; x < startX+duration; x++) {
                if(x >= xBound) {break;}
                else if(x < 0) {continue;}

                pastNodes.add(y*xBound+x);
            }
        }

        return this;
    }


}

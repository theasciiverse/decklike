package decklike.world.gen;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.apache.commons.rng.RestorableUniformRandomProvider;

public abstract class MapGen {
    protected final RestorableUniformRandomProvider rand;

    protected final int xBound; //Starts at 0.
    protected final int yBound; //Starts at 0.
    protected final int startX;
    protected final int startY;
    protected final int duration;

    protected int here;

    protected final IntSet pastNodes = new IntOpenHashSet();
    protected final IntSet acknowledgedNodes = new IntOpenHashSet();
    protected final IntSet toFill = new IntOpenHashSet();

    public MapGen(RestorableUniformRandomProvider random, int xBound, int yBound, int startX, int startY, int duration) {
        this(random, xBound, yBound, startX, startY, duration, new IntOpenHashSet());
    }

    public MapGen(RestorableUniformRandomProvider random, int xBound, int yBound, int startX, int startY, int duration, IntOpenHashSet existingGen) {
        this.rand = random;

        this.xBound = xBound;
        this.yBound = yBound;
        this.startX = startX;
        this.startY = startY;
        this.duration = duration;

        this.here = startY*xBound+startX;
        this.acknowledgedNodes.addAll(existingGen);
    }

    protected abstract boolean advance();
    public abstract MapGen generate();

    public final IntSet getResult() {
        return toFill;
    }

    public MapGen invert() {
        IntSet oldFill = new IntOpenHashSet();
        oldFill.addAll(toFill);
        toFill.clear();

        //Iterate over every tile on the map. To be filled is every tile that is *not* in the pre-existing set.
        for(int i = 0; i < xBound*yBound; i++) {
            if(!oldFill.contains(i)) {
                toFill.add(i);
            }
        }

        return this;
    }

}

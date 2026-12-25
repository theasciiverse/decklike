package decklike.world.gen;

import decklike.MathUtil;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.apache.commons.rng.RestorableUniformRandomProvider;

public class FillUnreachableGen extends MapGen {
    public IntSet toFill = new IntOpenHashSet();

    public FillUnreachableGen(RestorableUniformRandomProvider random, int xBound, int yBound, int startX, int startY, int duration, IntOpenHashSet existingGen) {
        super(random, xBound, yBound, startX, startY, duration, existingGen);
    }

    private boolean isNextMoveValid(int facing) {
        //Make sure the next move won't go out of bounds.
        short[] coords = MathUtil.toCoordsXY(here, xBound);
        if(facing == xBound || facing == -xBound) {
            int newPosY = coords[1] + facing/Math.abs(facing);
            if(newPosY >= yBound || newPosY < 0) {return false;}
        } else if (facing == -1 || facing == 1) {
            int newPosX = coords[0] + facing/Math.abs(facing);
            if(newPosX >= xBound || newPosX < 0) {return false;}
        }


        //Make sure the next move doesn't collide with existing nodes.
        return !acknowledgedNodes.contains(here+facing);
    }

    protected boolean advance() {
        int att = 0;
        int directionIndex;
        int facing = 0;
        while(att < 30) {
            att++;

            directionIndex = rand.nextInt(4);
            facing = switch(directionIndex) {
                case 0 -> 1;
                case 1 -> -1;
                case 2 -> xBound;
                case 3 -> -xBound;
                default -> facing;
            };

            if(isNextMoveValid(facing)) {
                pastNodes.add(here);
                here += facing;
                return true;
            }
        }
        return false;
    }

    public FillUnreachableGen generate() {
        int size = 0;
        int fails = 0;
        while(fails < 100 && size < duration) {
            if(advance()) {
                size++;
            } else {
                fails++;
            }
        }

        //Iterate over every tile on the map. To be filled is every tile that is *not* in the pre-existing set.
        for(int i = 0; i < xBound*yBound; i++) {
            if(!pastNodes.contains(i)) {
                toFill.add(i);
            }
        }

        return this;
    }
}

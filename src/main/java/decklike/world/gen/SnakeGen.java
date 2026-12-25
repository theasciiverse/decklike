package decklike.world.gen;

import decklike.MathUtil;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import org.apache.commons.rng.RestorableUniformRandomProvider;

public class SnakeGen extends MapGen {
    final float turnFreq;
    final int maxTiles; //The amount of tiles taken before the procedure ends. Separate from duration which is the amount of moves.

    int facing; //Facing is an increment for which the next node will be placed.
    int lastFacing = 0;

    public SnakeGen(RestorableUniformRandomProvider random, int xBound, int yBound, int startX, int startY, int duration, int tiles, float turnFreq) {
        this(random, xBound, yBound, startX, startY, duration, tiles, turnFreq, new IntOpenHashSet());
    }

    public SnakeGen(RestorableUniformRandomProvider random, int xBound, int yBound, int startX, int startY, int duration, int tiles, float turnFreq, IntOpenHashSet existingGen) {
        super(random, xBound, yBound, startX, startY, duration, existingGen);
        this.turnFreq = turnFreq;
        this.maxTiles = tiles;
        randomTurn();
    }

    private boolean isNextMoveValid() {
        //Make sure the next move won't go out of bounds.
        short[] coords = MathUtil.toCoordsXY(here, xBound);
        if(facing == xBound || facing == -xBound) {
            int newPosY = coords[1] + facing/Math.abs(facing);
            if(newPosY >= yBound || newPosY < 0) {return false;}
        } else if (facing == -1 || facing == 1) {
            int newPosX = coords[0] + facing/Math.abs(facing);
            if(newPosX >= xBound || newPosX < 0) {return false;}
        }


        //Make sure the next move doesn't collide with or face existing nodes.
        return !acknowledgedNodes.contains(here+facing) &&
                !acknowledgedNodes.contains(here+(facing*2));
    }

    private void randomTurn() {
        int att = 0;
        int directionIndex;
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
            if(facing == lastFacing) {facing = -lastFacing;} //Don't retry last facing.

            if(facing != lastFacing && isNextMoveValid()) {
                lastFacing = facing;
                break;
            } else {lastFacing = facing;}
        }
    }

    protected boolean advance() {
        //Turn if allowed or necessary.
        boolean willTurn = rand.nextFloat() < turnFreq || !isNextMoveValid();
        if(willTurn) {randomTurn();}

        //Move forward.
        if(isNextMoveValid()) {
            pastNodes.add(here);
            here += facing;
            return true;
        }
        return false;
    }

    public SnakeGen generate() {
        int going = 0;
        int fails = 0;
        while(fails < 100 && going < duration && pastNodes.size() < maxTiles) {
            if(advance()) {
                going++;
                fails = 0;
            } else {
                fails++;
            }
        }

        toFill.addAll(pastNodes);

        return this;
    }
}

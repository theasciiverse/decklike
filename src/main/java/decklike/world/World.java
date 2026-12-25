package decklike.world;

import decklike.Game;
import decklike.MathUtil;
import decklike.data.FileUtil;
import decklike.entity.*;
import decklike.option.GameSettings;
import decklike.world.gen.SnakeGen;
import it.unimi.dsi.fastutil.ints.*;
import org.apache.commons.rng.RestorableUniformRandomProvider;
import org.apache.commons.rng.simple.RandomSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.*;

public class World {
    private static final Logger LOGGER = LogManager.getLogger();
    @Nullable protected transient Game game = Game.getInstance();
    @Nullable protected transient GameSettings settings;

    private String gameVersion;

    private final long initSeed; //Initial seed for posterity.
    public final byte worldLength = 40;
    public final byte worldHeight = 15;
    public final byte layerLimit = 12;
    public final EntityRegistry entityRegistry;
    public final List<IntSet> walls = new ArrayList<>(); //Walls of each layer.
    public final List<IntSet> open = new ArrayList<>(); //Open area of each layer. Entities will consume this.
    public final IntList stairs = new IntArrayList();
    public final IntList shrines = new IntArrayList();
    public final Map<Integer, Treasure> treasure = new HashMap<>();
    public final String name;
    public final RestorableUniformRandomProvider genRand; //Random for world generation.
    public final RestorableUniformRandomProvider rand; //Random for all player and entity actions.

    public Player player;
    public final EntityMap entities = new EntityMap(); //This map does not include player.

    public int damageFlag = 0; //Used and modified by WorldScreen to indicate player has been damaged.
    public final List<Card> playerDiscarded = new ArrayList<>(); //Last player cards to be culled. Used for visual reference in WorldScreen.
    public String latestLog = ""; //Translation key, used by WorldScreen.
    public boolean shrineFlag = false;
    public boolean usedShrine = false; //If player already used shrine this layer.

    public boolean soul = true; //Whether or not the player used commands.
    public int saveTicks = 0;

    public World(String name, long seed, PlayerClass playerStart, @Nullable Set<WorldModifier> modifiers) {
        //Ensure modifiers is not null for later use.
        modifiers = modifiers == null ? new HashSet<>() : modifiers;
        //Get settings if not headless.
        if(game != null) {
            settings = game.getSettings();
        }
        //Establish game version (used to determine missing content when updated).
        Scanner versionFinder;
        try {
            versionFinder = new Scanner(new File("VERSION"));
        } catch(FileNotFoundException e) {
            throw new RuntimeException(e);
        }
        this.gameVersion = versionFinder.nextLine();
        versionFinder.close();

        //Fill in base world variables.
        this.name = name;
        this.initSeed = seed;
        this.genRand = RandomSource.ISAAC.create(initSeed);
        this.rand = RandomSource.ISAAC.create(initSeed);

        entityRegistry = FileUtil.readEntities();

        make(playerStart);
    }

    protected void make(PlayerClass playerStart) {
        //Build empty layers.
        for(int i = 0; i < layerLimit; i++) {
            open.add(new IntOpenHashSet());
            walls.add(new IntOpenHashSet());
            entities.add(new Int2ObjectLinkedOpenHashMap<>());
        }

        //Snake around.
        for(int i = 0; i < walls.size(); i++) {
            SnakeGen snek = new SnakeGen(genRand, worldLength, worldHeight, worldLength/2, worldHeight/2, 2000, 250, 0.85F);
            snek.generate();
            open.get(i).addAll(snek.getResult());
            walls.get(i).addAll(snek.invert().getResult());
        }

        //Stairs, randomly using common open areas from above and below.
        if(layerLimit > 1) {
            IntList common = new IntArrayList();
            int layer = -1;
            for(IntSet op : open) {
                layer++;
                if(layer == layerLimit-1) {break;} //We're done.
                common.addAll(op);
                common.retainAll(open.get(layer+1));
                common.removeAll(entities.get(layer).keySet()); //Don't spawn stairs on top of entities.
                stairs.add(common.getInt(genRand.nextInt(common.size())));

                //Ready common for next layer.
                common.clear();
            }
        }

        //Treasure
        IntSet trueOpen;
        for(int i = 0; i < layerLimit; i++) {
            trueOpen = new IntOpenHashSet(open.get(i));
            if(i < stairs.size()) {trueOpen.remove(stairs.getInt(i));} //Don't spawn on stairs.
            if(i > 0) { //Don't spawn where player comes out of stairs.
                trueOpen.remove(stairs.getInt(i-1));
            } else {trueOpen.remove((worldHeight/2)*worldLength+(worldLength/2));} //If the first layer, remove the centre where player spawns.
            trueOpen.removeAll(entities.get(i).keySet());

            treasure.put(i, new Treasure(
                    Treasure.randomTreasure(genRand, (i+1)*6),
                    trueOpen.toIntArray()[(genRand.nextInt(trueOpen.size()))])
            );
        }

        //Jester shrines.
        for(int i = 0; i < layerLimit; i++) {
            if((i+1) % 4 == 0) {
                trueOpen = new IntOpenHashSet(open.get(i));
                if(i < stairs.size()) {trueOpen.remove(stairs.getInt(i));} //Don't spawn on stairs.
                if(i > 0) { //Don't spawn where player comes out of stairs.
                    trueOpen.remove(stairs.getInt(i-1));
                } else {trueOpen.remove((worldHeight/2)*worldLength+(worldLength/2));} //If the first layer, remove the centre where player spawns.
                trueOpen.removeAll(entities.get(i).keySet()); //Don't spawn on top of entities.
                trueOpen.removeAll(treasure.keySet()); //Don't spawn on treasure.

                shrines.add(trueOpen.toIntArray()[(genRand.nextInt(trueOpen.size()))]);
            } else {
                shrines.add(-1); //No shrine.
            }
        }

        //Throw in player.
        player = new Player(playerStart, worldLength/2, worldHeight/2, 0);

        //Spawn entities
        doEntitySpawning();
    }

    protected void doEntitySpawning() {
        int poolLimit;
        int maxPoints;
        int minPoints;
        Set<String> valid;
        int tempSize;
        int score;
        int entrancePos;
        List<Entity> pending;
        Entity creature;
        int testPos;
        int distance;

        for(int layer = 0; layer < layerLimit-1; layer++) { //All layers but the last, where the Dragon rests.
            poolLimit = (layer+1)*26;
            maxPoints = (int)Math.round(poolLimit/4.5);
            minPoints = (int)Math.round(layer*3.5);

            //Calculate what entities can fit into the pool.
            valid = new HashSet<>();
            for(Entity ent : entityRegistry.getRegistryItems()) {
                score = 0;
                for(Card card : ent.inventory) {
                    if(card.pip() == 0) {
                        score += 10;
                    } else {score += card.pip()*card.suit();}
                }
                if(score <= maxPoints && score >= minPoints) {
                    valid.add(ent.id);
                }
            }
            LOGGER.info("Valid for layer {}: {}", layer, valid.stream().sorted().toList());

            //Add entities to the pool, randomly.
            score = 0; //Reuse score variable.
            pending = new ArrayList<>(); //List of entities to place in the next stage.
            tempSize = valid.size();
            while(score < poolLimit) {
                if(tempSize == 0) { //Failsafe
                    creature = entityRegistry.fromId("spook");
                } else {
                    creature = entityRegistry.fromId(valid.stream().toList().get(genRand.nextInt(tempSize)));
                }
                assert creature != null;
                for(Card card : creature.inventory) {
                    if(card.pip() == 0) {score += 10;
                    } else {score += card.pip()*card.suit();}
                }
                pending.add(creature);
            }

            //Set spawn conditions.
            IntSet trueOpen = new IntOpenHashSet(open.get(layer)); //Don't spawn in a wall.
            if(layer > 0) { //Don't spawn where player comes out of stairs.
                trueOpen.remove(stairs.getInt(layer-1));
            } else {
                trueOpen.remove((worldHeight/2)*worldLength+(worldLength/2)); //If the first layer, remove the centre where player spawns.
            }

            //Spawn entities.
            tempSize = trueOpen.size();
            score = 0; //Actually, this is attempts now.
            entrancePos = layer == 0 ? worldHeight*worldLength/2+worldLength/2 : stairs.getInt(layer-1);
            for(Entity toSpawn : pending) {
                while(score < 10) {
                    testPos = trueOpen.toIntArray()[genRand.nextInt(tempSize)];
                    distance = MathUtil.getDistance(entrancePos, testPos, worldLength);
                    if(distance > 4 && move(toSpawn, testPos%worldLength, testPos/worldLength, layer)) {
                        break;
                    } else {
                        score++;
                    }
                }
            }
        }

        //Dragor
        Entity dragor = entityRegistry.fromId("dragon");
        if(dragor == null) {LOGGER.error("Dragon is not in registry??");}
        IntSet trueOpen = open.get(layerLimit-1);
        entrancePos = stairs.getInt(layerLimit-2);
        trueOpen.remove(entrancePos); //Remove stairs.
        trueOpen.remove(treasure.get(layerLimit-1).pos()); //Remove hoard.
        int att = 0;
        testPos = trueOpen.toIntArray()[(genRand.nextInt(trueOpen.size()))];
        while(att < 1000) { //Position should not be within 5 steps of the entrance.
            att++;
            testPos = trueOpen.toIntArray()[(genRand.nextInt(trueOpen.size()))];
            distance = MathUtil.getDistance(entrancePos, testPos, worldLength);
            if(distance > 5) {
                break;
            } else if(att > 200 && distance > 4) {
                break;
            } else if(att > 500 && distance > 3) {
                break;
            } else if(att > 800 && distance > 1) {
                break;
            }
        }
        move(dragor, testPos%worldLength, testPos/worldLength, layerLimit-1);
        LOGGER.info("Valid for layer {}: [{}]", layerLimit-1, "dragon");
    }

    public void tickCurrentLayer() {
        List<Card> tempDiscarded = new ArrayList<>(playerDiscarded);
        playerDiscarded.clear();

        boolean tookDamage = false;
        int distanceFromPlayer;
        int distanceXFromPlayer;
        int distanceYFromPlayer;
        int simX;
        int simY;
        boolean los; //Line of sight
        for(Entity ent : new ArrayList<>(entities.get(player.z).values())) {
            if(ent == null) {continue;} //Failsafe in case of ???
            distanceXFromPlayer = player.x-ent.x;
            distanceYFromPlayer = player.y-ent.y;
            distanceFromPlayer = Math.max(Math.abs(distanceXFromPlayer), Math.abs(distanceYFromPlayer));

            if(distanceFromPlayer > 5) {
                doRandomMove(ent);
                continue;
            }
            //Determine if in line of sight.
            los = isInLOS(ent, player);

            simX = ent.x;
            simY = ent.y;
            if(!los || ent.inventory.size() <= 1) {doRandomMove(ent); //If player is not seen, or 1 card remains, move randomly.
            } else { //Do proper movement/attack procedures.
                //Determine what range to move to be highest suit, preferrably a suit equal to the current range.
                List<Card> validCards = new ArrayList<>();
                for(Card card : ent.inventory) {
                    if(card.suit() == distanceFromPlayer) {
                        validCards.add(card);
                    }
                }
                if(validCards.isEmpty()) { //Use overkill suits if there aren't any for the current range.
                    for(Card card : ent.inventory) {
                        if(card.suit() > distanceFromPlayer) {
                            validCards.add(card);
                        }
                    }
                }

                if(validCards.isEmpty()) { //If still no valid cards, move instead.
                    if(ent.x != player.x) {
                        simX += Math.min(1, Math.max(-1, (player.x-simX)));
                    }
                    if(simY != player.y) {
                        simY += Math.min(1, Math.max(-1, (player.y-simY)));
                    }
                    move(ent, simX, simY, ent.z);
                } else { //Attack.
                    Card toUse = validCards.get(rand.nextInt(validCards.size()));

                    playerDiscarded.addAll(player.damage(rand, toUse.pip()));
                    damageFlag = 20;
                    if(!player.living) { //Death discard pile's a little weird.
                        playerDiscarded.clear();
                        playerDiscarded.addAll(player.jesterRestored);
                    }

                    tookDamage = true;
                    ent.inventory.remove(toUse);
                }
            }
        }

        if(!player.living && player.jesterRestored.contains(new Card(0, 0))) { //If player died and has a jester.
            player.jesterRestored.remove(new Card(0, 0));
            playerDiscarded.clear();
            player.inventory.addAll(player.jesterRestored);
            player.living = true;
            latestLog = "log.death_averted";
        } else if(tookDamage) {
            player.jesterRestored.clear();
            player.jesterRestored.addAll(player.inventory);
            player.jesterRestored.addAll(playerDiscarded);

        } else { //Player didn't take damage, so don't have the discard pile be reset. Re-add what was already there the last turn.
            playerDiscarded.addAll(tempDiscarded);
        }


        if(saveTicks++ >= 10) {
            try {
                FileUtil.saveWorld(this, true);
            } catch(IOException e) {
                throw new RuntimeException(e);
            }
            saveTicks = 0;
        }
    }

    public boolean isInLOS(int x1, int y1, int x2, int y2, int z) {
        int distanceX = x1-x2;
        int distanceY = y1-y2;

        int xTokens = 0;
        int yTokens = 0;
        int simX = x1;
        int simY = y1;
        while(xTokens < Math.abs(distanceX) || yTokens < Math.abs(distanceY)) {
            //First try approaching closer to x, if not the same x.
            if(simX != x2) {
                xTokens++;
                simX += Math.min(1, Math.max(-1, (x2 - simX)));
            }
            if(simY != y2) {
                yTokens++;
                simY += Math.min(1, Math.max(-1, (y2 - simY)));
            }
            if(walls.get(z).contains(simY*worldLength+simX)) {
                return false;
            }
        }

        //Must also be in line of sight of target.
        xTokens = 0;
        yTokens = 0;
        simX = x2;
        simY = y2;
        while(xTokens < Math.abs(distanceX) || yTokens < Math.abs(distanceY)) {
            //First try approaching closer to x, if not the same x.
            if(simX != x1) {
                xTokens++;
                simX += Math.min(1, Math.max(-1, (x1 - simX)));
            }
            if(simY != y1) {
                yTokens++;
                simY += Math.min(1, Math.max(-1, (y1 - simY)));
            }
            if(walls.get(z).contains(simY*worldLength+simX)) {
                return false;
            }
        }
        return true;
    }

    public boolean isInLOS(Entity ent1, Entity ent2) {
        return isInLOS(ent1.x, ent1.y, ent2.x, ent2.y, ent2.z);
    }

    public boolean move(Entity entity, int x, int y, int z) {
        //First check if the move is valid. If not, abort.
        int newPos = y*worldLength+x;
        if(x >= worldLength ||
                x < 0 ||
                y >= worldHeight ||
                y < 0 ||
                entities.get(z).containsKey(newPos) ||
                walls.get(z).contains(newPos) ||
                (x == player.x && y == player.y && z == player.z)) {
            return false;
        }

        if(!(entity instanceof Player)) {
            //Remove the old entity from the map.
            entities.get(z).remove(entity.y*worldLength+entity.x);
            //Place the entity at its new position.
            entities.get(z).put(newPos, entity);
        } else {
            //Players can pick up treasure, if there is any.
            Treasure chest = treasure.get(player.z);
            if(chest != null && newPos == chest.pos()) {
                player.inventory.addAll(chest.cards());
                player.jesterRestored.addAll(chest.cards());
                treasure.remove(player.z);

                MathUtil.sortCards(player.inventory);
                MathUtil.sortCards(player.jesterRestored);

                //Write log.
                StringBuilder str = new StringBuilder("log.treasure ");
                for(Card card : chest.cards()) {
                    str.append(card.toString());
                    str.append("/");
                }
                str.trimToSize();

                latestLog = str.substring(0, str.length()-1);
            }

            //Is there a shrine here? Set flag if so.
            if(!usedShrine) {
                int shrine = shrines.getInt(player.z);
                shrineFlag = newPos == shrine;
            }
        }

        entity.x = x;
        entity.y = y;
        entity.z = z;

        return true;
    }

    public void doRandomMove(Entity entity) {
        int[] incs = new int[2];
        int newX;
        int newY;
        for(int att = 0; att < 30; att++) {
            //Get increments.
            for(int i = 0; i < incs.length; i++) {
                incs[i] = rand.nextInt(-1, 3);
            }

            //Set new attempted positions.
            if(incs[0] == 2) {
                newX = entity.x;
            } else {newX = entity.x+incs[0];}
            if(incs[1] == 2) {
                newY = entity.y;
            } else {newY = entity.y+incs[1];}

            //Try to move.
            if(move(entity, newX, newY, entity.z)) {
                break;
            }
        }
    }

    public int shrineCost() {
        if(player == null) {return 1;}
        return (player.z+1)*4;
    }

    public void postDeserialize() {

    }
}

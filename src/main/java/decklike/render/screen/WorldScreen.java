package decklike.render.screen;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextCharacter;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.MathUtil;
import decklike.TextUtil;
import decklike.assets.AudioType;
import decklike.data.FileUtil;
import decklike.entity.Card;
import decklike.entity.Entity;
import decklike.entity.Player;
import decklike.option.GameSettings;
import decklike.option.KeyList;
import decklike.option.RangeFormat;
import decklike.world.Treasure;
import decklike.world.World;
import decklike.command.CommandRegistry;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class WorldScreen extends GameScreen {
    private final GameSettings gameSettings;

    private final World world;
    private final Player player;

    public int consoleEnabled = 0;
    public String consoleString = "";
    public int consoleCursor = 0;
    public final List<String> commandHistory = new ArrayList<>();
    public int consoleHistoryIndex = -1;
    public boolean commandSeemsValid = false;
    public boolean lastShrineAudit = false;

    private Entity focus;
    @Nullable private List<Entity> inRange; //Updated when a card is called to be played. Null otherwise.
    private int targetIndex;
    private boolean lookMode = false;

    private final int infoStartX;
    private String protectedCards;
    private List<Card> lastInventory;


    public WorldScreen(Game game, Screen window, World world) {
        super(game, window);
        this.gameSettings = game.getSettings();

        this.world = world;
        this.player = world.player;

        this.infoStartX = world.worldLength + 2;
        this.focus = player;

        renewProtected();

        keybindHelps.put("up", l->String.valueOf(l.moveUpKey));
        keybindHelps.put("gameplay.play_card", l->String.valueOf(l.playCard));
        keybindHelps.put("word.look", l->String.valueOf(l.lookKey));
        keybindHelps.put("gameplay.wait", l->String.valueOf(l.waitKey));
        keybindHelps.put("gameplay.jester", (l)->String.valueOf(l.jester));
        keybindHelps.put("gameplay.wait_until_sight", (l)->String.valueOf(l.waitUntilSight));
        keybindHelps.put("console", l->String.valueOf(l.consoleKey));
    }

    @Override
    public void display(TextGraphics textG) {
        super.display(textG);

        TerminalSize size = textG.getSize();

        flushBox(textG, (short)(size.getColumns()-2), (short)(size.getRows()-3), (short)1, (short)1, TextColor.ANSI.BLACK);

        drawMap(textG, size);
        drawInfo(textG, size);
        drawLog(textG, size);
    }

    private void drawLog(TextGraphics textG, TerminalSize size) {
        int logRow = size.getRows()-1;

        flushBox(textG, (short)(size.getColumns()-1), (short)1, (short)0, (short)(size.getRows()-1), TextColor.ANSI.BLACK);

        //Console nonsense.
        if(consoleEnabled > 0) {
            textG.setBackgroundColor(backColour).setForegroundColor(commandSeemsValid ? TextColor.ANSI.WHITE_BRIGHT : TextColor.ANSI.RED_BRIGHT)
                    .putString(0, logRow, consoleString);

            char consoleKey = game.getSettings().keys.consoleKey;
            //Add tint to cursor position if cursor is on screen.
            if(consoleCursor <= size.getColumns()) {
                char cursorChar = textG.getCharacter(consoleCursor, logRow).getCharacter();
                textG.setBackgroundColor(TextColor.ANSI.BLACK_BRIGHT).setCharacter(consoleCursor, logRow, cursorChar);
            }

            if(consoleString.isEmpty()) { //If empty, tell player that they are currently in console.
                textG.setBackgroundColor(TextColor.ANSI.BLACK).setForegroundColor(TextColor.ANSI.BLACK_BRIGHT)
                        .putString(1, logRow, TextUtil.translate(consoleEnabled == 1 ? "menu.world.how_to_exit_console" :
                                consoleEnabled == 2 ? "menu.world.how_to_attack" :
                                "menu.world.how_to_sacrifice", new String[]{String.valueOf(consoleKey), String.valueOf(world.shrineCost())}));
            }
        } else if(!player.living) {
            textG.setForegroundColor(TextColor.ANSI.RED_BRIGHT);
            textG.putString(0, logRow, TextUtil.translate("log.death"));
        } else if(world.latestLog != null) { //Print latest log.
            String[] log = world.latestLog.split(" ");
            String[] data = new String[log.length-1];
            System.arraycopy(log, 1, data, 0, data.length);

            textG.setForegroundColor(TextColor.ANSI.YELLOW_BRIGHT);
            textG.putString(0, logRow, TextUtil.translate(log[0], data));
        }
    }

    private void drawInfo(TextGraphics textG, TerminalSize size) {
        //Draw basic info stuff.
        //Line 0 : show layer.
        String temp = TextUtil.translate("gameplay.layer") + " " + player.z;
        textG.setForegroundColor(TextColor.ANSI.WHITE).putString((infoStartX + size.getColumns())/2-temp.length()/2-1, 0, temp);

        String name = TextUtil.translate("entity." + focus.id);
        if(focus == player) {
            //First line
            textG.setForegroundColor(world.damageFlag == 0 ? TextColor.ANSI.YELLOW_BRIGHT : TextColor.ANSI.RED_BRIGHT);
            textG.putString(infoStartX + name.length() + 3, 1, protectedCards);
            textG.putString(infoStartX, 1, player.tile);
            textG.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);
            textG.putString(infoStartX+2, 1, name);

            //Second line.
            textG.putString(infoStartX, 2, player.inventory.size()+" / "+player.jesterRestored.size()+" restorable");
        } else {
            //First line.
            textG.setForegroundColor(TextColor.ANSI.RED);
            textG.putString(infoStartX, 1, focus.tile);
            textG.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);
            textG.putString(infoStartX + 2, 1, TextUtil.translate("entity." + focus.id));
            textG.putString(infoStartX + name.length() + 3, 1, "(" +
                    MathUtil.getDistance(player, focus) + " tiles)");

            //Second line.
            textG.putString(infoStartX, 2, focus.inventory.size() + " cards");
        }

        //Draw list of cards.
        textG.setForegroundColor(TextColor.ANSI.YELLOW_BRIGHT);
        temp = "==CARDS==";
        textG.putString((infoStartX + size.getColumns())/2-temp.length()/2-1, 3, temp);

        int infoLength = size.getColumns()-1-infoStartX;
        RangeFormat rF = gameSettings.rangeFormat;
        int currentLine = 0;
        int currentLength = 0;
        String cardString;
        for(Card card : focus.inventory) {
            cardString = card.toString(rF);
            if(currentLength + cardString.length()+1 > infoLength) {
                currentLine++;
                currentLength = 0;
            }

            textG.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);
            textG.putString(infoStartX + currentLength, 4+currentLine, String.valueOf(card.pip()));
            textG.setForegroundColor(rF.colour(card.suit()));
            textG.putString(infoStartX + currentLength + String.valueOf(card.pip()).length(), 4+currentLine, rF.translate(card.suit()));

            currentLength += cardString.length()+1;
        }

        //Draw discard pile if player.
        if(focus instanceof Player) {
            textG.setForegroundColor(TextColor.ANSI.YELLOW_BRIGHT);
            temp = "==DISCARD==";
            textG.putString((infoStartX+size.getColumns())/2-temp.length()/2-1, 5+currentLine, temp);

            currentLength = 0;
            for(Card card : world.playerDiscarded) {
                cardString = card.toString(rF);
                if(currentLength+cardString.length()+1 > infoLength) {
                    currentLine++;
                    currentLength = 0;
                }

                textG.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);
                textG.putString(infoStartX+currentLength, 6+currentLine, String.valueOf(card.pip()));
                textG.setForegroundColor(rF.colour(card.suit()));
                textG.putString(infoStartX+currentLength+String.valueOf(card.pip()).length(), 6+currentLine, rF.translate(card.suit()));

                currentLength += cardString.length()+1;
            }
        }
    }

    private void drawMap(TextGraphics textG, TerminalSize size) {
        int layer = player.z;

        int dock = size.getRows()-3-(Math.max(0, size.getRows()-game.defaultRows));

        //Render world walls for the current layer.
        textG.setForegroundColor(TextColor.ANSI.BLACK_BRIGHT);
        short[] coords;
        for(int i : world.walls.get(layer)) {
            coords = MathUtil.toCoordsXY(i, 40);
            textG.setCharacter(coords[0] + 1, dock-coords[1], '#');
        }
        //Render empty tiles as dots if enabled.
        if(gameSettings.dotEmpty) {
            for(int i : world.open.get(layer)) {
                coords = MathUtil.toCoordsXY(i, 40);
                textG.setCharacter(coords[0]+1, dock-coords[1], '.');
            }
        }

        //Render treasure
        Treasure treasure = world.treasure.get(player.z);
        if(treasure != null) {
            textG.setForegroundColor(TextColor.ANSI.YELLOW_BRIGHT);
            coords = MathUtil.toCoordsXY(treasure.pos(), world.worldLength);
            textG.setCharacter(coords[0]+1, dock-coords[1], '~');
        }

        //Render shrines
        if(world.shrines.getInt(player.z) != -1) {
            textG.setForegroundColor(TextColor.ANSI.MAGENTA);
            coords = MathUtil.toCoordsXY(world.shrines.getInt(player.z), world.worldLength);
            textG.setCharacter(coords[0]+1, dock-coords[1], 'Ω');
        }

        //Render stairs
        if(player.z <= world.layerLimit-2) {
            textG.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);
            coords = MathUtil.toCoordsXY(world.stairs.getInt(player.z), world.worldLength);
            textG.setCharacter(coords[0]+1, dock-coords[1], '<');
        }

        //Render entities
        int pos;
        Entity entity;
        for(Int2ObjectMap.Entry<Entity> entry : world.entities.get(player.z).int2ObjectEntrySet()) {
            pos = entry.getIntKey();
            entity = entry.getValue();
            coords = MathUtil.toCoordsXY(pos, world.worldLength);

            textG.setForegroundColor(entity.inventory.size() <= 1 ?
                    TextColor.ANSI.WHITE : MathUtil.getDistance(player, entity) < 6 && world.isInLOS(player, entity) ?
                                           TextColor.ANSI.MAGENTA_BRIGHT : TextColor.ANSI.RED);
            textG.setCharacter(coords[0]+1, dock-coords[1], entity.tile.charAt(0));
        }

        //Render player.
        if(player.living) {
            textG.setForegroundColor(world.damageFlag == 0 ? TextColor.ANSI.YELLOW_BRIGHT : TextColor.ANSI.RED_BRIGHT);
            textG.setCharacter(player.x+1, dock-player.y, player.tile.charAt(0));

            world.damageFlag--;
            world.damageFlag = Math.max(world.damageFlag, 0);
        }

        //Render combat stuff.
        if(inRange != null) {
            Entity target = inRange.get(targetIndex);
            textG.setForegroundColor(TextColor.ANSI.RED_BRIGHT).setBackgroundColor(lookMode ? TextColor.ANSI.BLUE : TextColor.ANSI.YELLOW);
            textG.putString(target.x+1, dock-target.y, target.tile);
            textG.setBackgroundColor(backColour);
        }
    }

    @Override
    public void handleInput() throws IOException {
        super.handleInput();
        if(keyStroke != null) {
            Character key = keyStroke.getCharacter();
            KeyList keys = gameSettings.keys;

            if(consoleEnabled > 0) { //If typing in console, navigate typing.
                if(key != null && keyStroke.getKeyType() == KeyType.Character) {
                    //If console key, enable console.
                    if(key != keys.consoleKey && key != keys.help) {
                        //Add character.
                        consoleString =
                                (consoleString.substring(0, consoleCursor)+key+consoleString.substring(
                                        consoleCursor)).toLowerCase();
                        consoleCursor++;
                    }
                } else if(keyStroke.getKeyType() == KeyType.ArrowUp && !commandHistory.isEmpty()) {
                    consoleHistoryIndex--;
                    if(consoleHistoryIndex < 0) {
                        consoleHistoryIndex = commandHistory.size()-1;
                    }
                    consoleString = commandHistory.get(consoleHistoryIndex);
                    consoleCursor = consoleString.length();
                } else if(keyStroke.getKeyType() == KeyType.ArrowDown && !commandHistory.isEmpty()) {
                    consoleHistoryIndex++;
                    if(consoleHistoryIndex >= commandHistory.size()) {
                        consoleHistoryIndex = 0;
                    }
                    consoleString = commandHistory.get(consoleHistoryIndex);
                    consoleCursor = consoleString.length();
                } else if(keyStroke.getKeyType() == KeyType.End) {
                    consoleCursor = (short)(consoleString.length());
                } else if(keyStroke.getKeyType() == KeyType.ArrowRight) {
                    consoleCursor = (short)Math.min(consoleString.length(), consoleCursor+1);
                } else if(keyStroke.getKeyType() == KeyType.Home) {
                    consoleCursor = 0;
                } else if(keyStroke.getKeyType() == KeyType.ArrowLeft) {
                    consoleCursor = (short)Math.max(0, consoleCursor-1);
                } else if(keyStroke.getKeyType() == KeyType.Backspace && consoleCursor != 0) {
                    consoleString =
                            consoleString.substring(0, consoleCursor-1)+(consoleCursor == consoleString.length() ?
                                    "" : consoleString.substring(consoleCursor));
                    //TODO Update text prediction.
                    consoleCursor--;
                }

                if(consoleEnabled == 3) {
                    lastShrineAudit = auditSacrifice(assessSacrifice(consoleString)) >= world.shrineCost();
                }

                commandSeemsValid = consoleEnabled == 1 ?
                        CommandRegistry.getRegistry().seemsValid(consoleString) : consoleEnabled == 2 ?
                                                                                  !(Card.fromString(consoleString).suit() == -1) : lastShrineAudit;
            } else { //Not in console.
                if(player.living && inRange == null) {
                    if(key != null) {
                        if(key == keys.northKey) {
                            if(world.move(player, player.x, player.y+1, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.eastKey) {
                            if(world.move(player, player.x+1, player.y, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.southKey) {
                            if(world.move(player, player.x, player.y-1, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.westKey) {
                            if(world.move(player, player.x-1, player.y, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.northwestKey) {
                            if(world.move(player, player.x-1, player.y+1, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.northeastKey) {
                            if(world.move(player, player.x+1, player.y+1, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.southwestKey) {
                            if(world.move(player, player.x-1, player.y-1, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.southeastKey) {
                            if(world.move(player, player.x+1, player.y-1, player.z)) {world.tickCurrentLayer();}
                        } else if(key == keys.waitKey) {
                            //Try to reactivate shrine if standing on
                            if(!world.usedShrine && world.shrines.getInt(player.z) == player.y*world.worldLength+player.x) {
                                world.shrineFlag = true;
                            } else {world.tickCurrentLayer();}
                        } else if(key == keys.waitUntilSight && !world.entities.get(player.z).isEmpty()) {
                            int att = 0;
                            while(att++ < 1000 &&
                                    world.entities.get(player.z).keySet().intStream().noneMatch(p -> {
                                        int x = p%world.worldLength;
                                        int y = p/world.worldLength;
                                        return MathUtil.getDistance(x, y, player.x, player.y) < 6 &&
                                                world.isInLOS(x, y, player.x, player.y, player.z);
                                    })
                            ) {
                                world.tickCurrentLayer();
                            }

                        } else if(key == keys.moveUpKey) {
                            int playerPos = player.y*world.worldLength+player.x;
                            if(player.z < world.stairs.size() && playerPos == world.stairs.getInt(player.z)) { //The last layer has no stairs.
                                player.z++;
                                world.usedShrine = false;
                            }
                        } else if(key == keys.playCard) {
                            attemptPlay();
                        }
                    }


                    if(keyStroke.getKeyType() == KeyType.ArrowUp) {
                        if(world.move(player, player.x, player.y+1, player.z)) {world.tickCurrentLayer();}
                    } else if(keyStroke.getKeyType() == KeyType.ArrowRight) {
                        if(world.move(player, player.x+1, player.y, player.z)) {world.tickCurrentLayer();}
                    } else if(keyStroke.getKeyType() == KeyType.ArrowDown) {
                        if(world.move(player, player.x, player.y-1, player.z)) {world.tickCurrentLayer();}
                    } else if(keyStroke.getKeyType() == KeyType.ArrowLeft) {
                        if(world.move(player, player.x-1, player.y, player.z)) {world.tickCurrentLayer();}
                    } else if((keyStroke.getKeyType() == KeyType.Home)) {
                        if(world.move(player, player.x-1, player.y+1, player.z)) {world.tickCurrentLayer();}
                    } else if((keyStroke.getKeyType() == KeyType.PageUp)) {
                        if(world.move(player, player.x+1, player.y+1, player.z)) {world.tickCurrentLayer();}
                    } else if((keyStroke.getKeyType() == KeyType.End)) {
                        if(world.move(player, player.x-1, player.y-1, player.z)) {world.tickCurrentLayer();}
                    } else if((keyStroke.getKeyType() == KeyType.PageDown)) {
                        if(world.move(player, player.x+1, player.y-1, player.z)) {world.tickCurrentLayer();}
                    }
                } else if (inRange != null) { //We're in targetting mode.
                    if(key != null) {
                        if(!lookMode && key == keys.playCard) {
                            consoleEnabled = 2;
                        }
                    }

                    //Adjust target indexes.
                    if(keyStroke.getKeyType() == KeyType.ArrowUp) { targetIndex++;
                    } else if(keyStroke.getKeyType() == KeyType.ArrowRight) { targetIndex++;
                    } else if(keyStroke.getKeyType() == KeyType.ArrowDown) { targetIndex--;
                    } else if(keyStroke.getKeyType() == KeyType.ArrowLeft) { targetIndex--;}

                    if(inRange != null) {
                        if(targetIndex >= inRange.size()) {
                            targetIndex = 0;
                        } else if(targetIndex < 0) {targetIndex = inRange.size()-1;}
                        focus = inRange.get(targetIndex);
                    }

                } else {
                    //Only if player dead.
                }

                if(inRange == null) {
                    //Regardless of player alive status.
                    if(key != null) {
                        if(key == keys.jester) { //Jester works regardless of if player is alive.
                            if(!world.playerDiscarded.isEmpty() && (player.inventory.contains(new Card(0, 0)) || player.jesterRestored.contains(
                                    new Card(0, 0)))) {
                                MathUtil.sortCards(player.jesterRestored);
                                player.inventory.clear();
                                player.jesterRestored.remove(new Card(0, 0));
                                world.playerDiscarded.clear();
                                player.inventory.addAll(player.jesterRestored);
                                player.living = true;
                            }
                        }
                    }
                } else { //Range mode active.

                }

                //Regardless of range mode or life.
                if(key != null) {
                    if(key == keys.lookKey) {
                        if(lookMode) {
                            clearTargetting();
                        } else if(!world.entities.get(player.z).isEmpty()) {
                            lookMode = true;
                            inRange = world.entities.get(player.z).values().stream().toList();
                            focus = inRange.get(targetIndex);
                        }
                    }
                }
            }
            //Regardless of anything
            if(key != null ) {
                if(key == keys.consoleKey) {
                    if(consoleEnabled > 0) {
                        clearConsole();
                    } else {consoleEnabled = 1;}
                }
            }

            if(keyStroke.getKeyType() == KeyType.Enter) {
                doEnterKeyThings();
            } else if(keyStroke.getKeyType() == KeyType.Escape) {
                doCancelKeyThings();
            }

            renewProtected(); //Renew all protected cards each move.
            if(world.shrineFlag && player.living) { //Identify if we should shrine prompt.
                consoleEnabled = 3;
                world.shrineFlag = false;
            }
        }
    }

    private void renewProtected() {
        if(lastInventory == null || !lastInventory.equals(player.inventory)) {
            List<Card> pCards = player.determineProtected();
            pCards.remove(new Card(0, 0)); //Remove the jester as that's already implied.
            StringBuilder str = new StringBuilder();
            for(Card card : pCards) {
                str.append(card.toString(gameSettings.rangeFormat));
                str.append(" ");
            }
            str.trimToSize();

            lastInventory = new ArrayList<>(player.inventory);
            protectedCards = str.toString();
        }
    }

    private void attack() {
        if(inRange == null) {return;}

        Card card = Card.fromString(consoleString);
        clearConsole();

        Entity target = inRange.get(targetIndex);

        //Validate card.
        if(card.equals(new Card(0, 0))) { //Is card a jester?
            world.latestLog = "log.jester_attack";
            clearTargetting();
            return;
        }
        if(card.suit() == -1 || card.pip() == 0) { //Confirm card is a card.
            world.latestLog = "log.not_a_card";
            clearTargetting();
            return;
        }

        //Confirm if card is applicable.
        if(!player.inventory.contains(card)) { //Does player have card?
            world.latestLog = "log.missing_card";
            clearTargetting();
            return;
        }
        if(Math.abs(target.x-player.x) > card.suit() || Math.abs(target.y-player.y) > card.suit()) { //Does card have range?
            world.latestLog = "log.low_range";
            clearTargetting();
            return;
        }


        world.latestLog = "log.attack" + " " +
                TextUtil.translate("entity." + target.id) + " " +
                (target.inventory.contains(new Card(0, 0)) ? 0 : card.pip());

        List<Card> loot = inRange.get(targetIndex).damage(world.rand, card.pip());
        player.inventory.remove(card);
        world.playerDiscarded.add(card);
        if(!target.living) {
            player.inventory.addAll(loot);
            player.jesterRestored.addAll(loot);
            world.entities.get(player.z).remove(target.y*world.worldLength+target.x);

            MathUtil.sortCards(player.inventory);
            MathUtil.sortCards(player.jesterRestored);

            if(target.id.equals("dragon")) {
                world.latestLog = "log.victory";
            }
        } else {
            game.getAudioManager().queueSound("entity_hurt.wav", AudioType.MISC);
        }

        clearTargetting();
        world.tickCurrentLayer();
    }

    private void attemptPlay() {
        //Get maximum range.
        int maxRange = 1;
        for(Card card : player.inventory) {maxRange = Math.max(maxRange, card.suit());}

        //Iterate through all entities
        List<Entity> valid = new ArrayList<>();
        for(Entity ent : world.entities.get(player.z).values()) {
            if(Math.abs(ent.x-player.x) <= maxRange && Math.abs(ent.y-player.y) <= maxRange && world.isInLOS(player, ent)) {
                valid.add(ent);
            }
        }

        if(valid.isEmpty()) {
            inRange = null;
            world.latestLog = "log.out_of_range";
        } else if (valid.size() == 1){
            inRange = valid;
            focus = inRange.get(targetIndex);
            consoleEnabled = 2;
        } else {
            inRange = valid;
            focus = inRange.get(targetIndex);
        }
    }

    private void attemptSacrifice() {
        List<Card> sacrifice = assessSacrifice(consoleString);
        if(auditSacrifice(sacrifice) >= world.shrineCost()) {
            //Remove sacrifice.
            player.inventory.removeAll(sacrifice);
            player.jesterRestored.removeAll(sacrifice);

            //Add jester.
            player.inventory.add(new Card(0, 0));
            player.jesterRestored.add(new Card(0, 0));
            MathUtil.sortCards(player.inventory);
            MathUtil.sortCards(player.jesterRestored);

            //Finish up.
            world.usedShrine = true;
            world.shrineFlag = false;
            world.latestLog = "log.sacrifice";
            clearConsole();
            game.getAudioManager().queueSound("shrine.wav", AudioType.MISC);
        }
    }

    private int auditSacrifice(List<Card> sacrifice) {
        if(sacrifice == null || sacrifice.isEmpty()) {return -1;}

        int pips = 0;
        List<Card> virtualInv = new ArrayList<>(player.inventory);
        for(Card c : sacrifice) {
            if(c.equals(new Card(0, 0))) {return -1;} //No jesters sacrificed for jesters.
            if(virtualInv.contains(c)) {
                virtualInv.remove(c);
                pips += c.pip();
            }
        }

        return pips >= world.shrineCost() ? pips : -1;
    }

    private List<Card> assessSacrifice(String sacrifice) {
        if(sacrifice == null || sacrifice.isBlank()) {return new ArrayList<>();}
        String[] data = sacrifice.split(" ");
        List<Card> inventory = new ArrayList<>();
        for(String datum : data) {
            if(datum == null || datum.isEmpty() || datum.length()==1) {return new ArrayList<>();}
            try {
                if(Integer.parseInt(datum.substring(0, 1)) == 0) { //Jesters are plain 0s.
                    inventory.add(new Card(0, 0));
                } else {
                    inventory.add(
                            Card.fromString(datum)
                    );
                }
            } catch(NumberFormatException e) {
                return new ArrayList<>();
            }
        }

        return inventory;
    }

    protected void doEnterKeyThings() {
        if(consoleEnabled == 1) { //Console
            if(CommandRegistry.getRegistry().parseAndExecute(consoleString, world)) {
                //If command succeeded, flag world.
                world.soul = false;
            }
            commandHistory.add(consoleString);
            clearConsole();
        } else if(consoleEnabled == 2) { //Prepare targetting.
            attack();
        } else if(consoleEnabled == 3) {
            attemptSacrifice();
        } else if(inRange != null) {
            consoleEnabled = 2;
        }
    }


    protected void doCancelKeyThings() {
        if(keyStroke.getKeyType()==KeyType.Escape && keyStroke.isShiftDown()) {
            FileUtil.lastMapScreenshot = getSaveInfoShot();
            game.currentScreen = new EscapeScreen(this, game, window);
        } else if(inRange != null) {
            clearTargetting();
        } else if(consoleEnabled > 0) {
            clearConsole();
        } else {
            FileUtil.lastMapScreenshot = getSaveInfoShot();
            game.currentScreen = new EscapeScreen(this, game, window);
        }
    }

    public void clearConsole() {
        consoleEnabled = 0;
        consoleString = "";
        consoleCursor = 0;
        consoleHistoryIndex = -1;
        commandSeemsValid = false;
    }

    public void clearTargetting() {
        targetIndex = 0;
        inRange = null;
        clearConsole();
        lookMode = false;

        focus = player;
    }

    public String getSaveInfoShot() {
        StringBuilder mapAndInfoBuilder = new StringBuilder();
        int rows = window.getTerminalSize().getRows();
        int columns = window.getTerminalSize().getColumns();
        int dock = rows-3-(Math.max(0, rows-game.defaultRows));
        Player p = player;
        for(int y = p.y-6; y < p.y+6 && y < rows; y++) {
            for(int x = p.x-8; x < p.x+8 && x < columns; x++) {
                TextCharacter character = window.getFrontCharacter(x+1, dock-y);
                if(character == null) {
                    mapAndInfoBuilder.append(" ");
                } else {
                    mapAndInfoBuilder.append(character.getCharacter());
                }
            }
            mapAndInfoBuilder.append("\n");
        }
        return mapAndInfoBuilder.toString();
    }
}

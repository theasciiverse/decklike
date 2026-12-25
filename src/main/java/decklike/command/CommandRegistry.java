package decklike.command;

import decklike.Game;
import decklike.world.World;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import org.apache.commons.rng.RestorableUniformRandomProvider;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.InvocationTargetException;
import java.util.*;

public final class CommandRegistry {
    private final Logger LOGGER = LogManager.getLogger();

    private static final CommandRegistry instance = new CommandRegistry();
    private final LinkedHashSet<Command> commands = new LinkedHashSet<>();

    public static CommandRegistry getRegistry() {return instance;}

    /**
     * Parse a given String as if it were a command.
     * @return True if the command provided is valid, otherwise false.
     */
    public boolean parseAndExecute(String command, World world) {
        //Get instance of Game which will be reused.
        Game game = Game.getInstance();

        //Clean command
        command = command.toLowerCase().strip().trim();

        //Get each item of the command.
        String[] items = command.split(" ");

        Set<Command> allCommands = this.getRegistryItems();
        Command target = null;
        for(Command cmd : allCommands) {
            if(items[0].equals(cmd.id)) {
                target = cmd;
            }
        }
        if(target == null) {
            LOGGER.warn("`{}` is not a valid command! Refer to COMMANDS.md?", items[0]);
            return false;
        }

        //Get indexes of parameters
        IntList paramItems = new IntArrayList();
        for(int i = 1; i < items.length; i++) {
            if(items[i].startsWith("--")) {paramItems.add(i);}
        }

        //Go ahead and execute the command if there are no parameters to work with.
        if(paramItems.isEmpty()) {
            //Don't execute a command with multiple items but no params, as this is an error.
            if(items.length > 1) {
                LOGGER.warn("Command {} specified with additional items but no parameters!", target.id);
                return false;
            }

            return target.coreAction.onTrigger(target, game, world);
        }

        //Handle params.
        int paramQuant = paramItems.size();
        String paramString;
        ParameterAction targetParam;
        List<String> values;
        int paramItemsIndex = 0;
        for(int paramIndex : paramItems) {
            targetParam = null;
            paramString = items[paramIndex].substring(2);
            for(ParameterAction action : target.parameters.values()) {
                if(action.getName().equals(paramString)) {
                    targetParam = action;
                    break;
                }
            }
            //If invalid parameter don't execute command.
            if(targetParam == null) {
                LOGGER.warn("Command {} specified a parameter --{}, which does not exist!", target.id, paramString);
                return false;
            }

            //Get values.
            values = new ArrayList<>();
            if(paramItems.getInt(paramQuant-1) == paramIndex) {
                //If last in list use remaining items.
                values.addAll(Arrays.asList(items).subList(paramIndex+1, items.length));
            } else {
                //Use items up until the next param.
                values.addAll(Arrays.asList(items).subList(paramIndex+1, paramItems.getInt(paramItemsIndex+1)));
            }

            //Execute parameter, but terminate command if parameter is specified incorrectly.
            if(!targetParam.onTrigger(target, values, game, world)) {
                LOGGER.warn("Command {} failed due to faulty parameter(s)!", target.id);
                return false;
            }

            //Increment paramItemsIndex.
            paramItemsIndex++;
        }

        //Execute the command.
        return target.coreAction.onTrigger(target, game, world);
    }

    public boolean seemsValid(String command) {
        //Clean command
        command = command.toLowerCase().strip().trim();

        //Get each item of the command.
        String[] items = command.split(" ");

        Set<Command> allCommands = this.getRegistryItems();
        Command target = null;
        for(Command cmd : allCommands) {
            if(items[0].equals(cmd.id)) {
                target = cmd;
            }
        }
        if(target == null) {return false;}

        //Get indexes of parameters
        IntList paramItems = new IntArrayList();
        for(int i = 1; i < items.length; i++) {
            if(items[i].startsWith("--")) {paramItems.add(i);}
        }

        //Valid if there are no parameters to work with.
        if(paramItems.isEmpty()) {
            //A command with multiple items but no params is an error.
            return items.length == 1;
        }

        //Handle params.
        int paramQuant = paramItems.size();
        String paramString;
        ParameterAction targetParam;
        List<String> values;
        for(int paramIndex : paramItems) {
            targetParam = null;
            paramString = items[paramIndex].substring(2);
            for(ParameterAction action : target.parameters.values()) {
                if(action.getName().equals(paramString)) {
                    targetParam = action;
                    break;
                }
            }
            //If invalid parameter don't execute command.
            if(targetParam == null) {
                return false;
            }
        }

        return true;
    }

    /**
     * Append a command to registry.
     * @param command The command to append.
     */
    public void registerCommand(Command command) {
        boolean register = true;
        for(Command toCompare : commands) {
            if(toCompare.id.equals(command.id)) {
                LOGGER.warn(command.id, "{} conflicts with another ID! It will not be registered.");
                register = false;
                break;
            }
        }
        if(register) {commands.add(command);}
    }

    public Command fromId(String id) {
        for(Command command : commands) {
            if(id.equals(command.id)) {
                try {
                    return command.getClass().getDeclaredConstructor().newInstance();
                } catch(InstantiationException|NoSuchMethodException|InvocationTargetException|
                        IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
        }
        return null;
    }

    /**
     * Returns a position-sorted set of all objects in this registry.
     * @return Set of all registered objects.
     */
    public Set<Command> getRegistryItems() {
        return new LinkedHashSet<>(commands.stream().map(c -> {
            try {
                return c.getClass().getDeclaredConstructor().newInstance();
            } catch(InstantiationException|InvocationTargetException|NoSuchMethodException|IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }).toList());
    }

    public List<Command> getShuffledRegistryItems(RestorableUniformRandomProvider rand) {
        int size = getSize();
        List<Command> list = new ArrayList<>(commands);
        Command[] array = list.toArray(Command[]::new);

        for(int i = size; i > 1; --i) {
            swap(array, i-1, rand.nextInt(i));
        }

        ListIterator<Command> it = list.listIterator();
        for(Command e : array) {
            it.next();
            it.set(e);
        }

        return list;
    }

    private static void swap(Command[] array, int i1, int i2) {
        Command tmp = array[i1];
        array[i1] = array[i2];
        array[i2] = tmp;
    }

    public int getSize() {
        return commands.size();
    }
}

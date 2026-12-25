package decklike.command;

import decklike.Game;
import decklike.world.World;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

public interface ParameterAction {
    /**
     * The primary intent of parameters is to append data to customData of a Command.
     * @return True if the formatting of the parameter is valid, otherwise false.
     */
    boolean onTrigger(Command command, List<String> values, @Nullable Game game, World world);
    String getName();
}

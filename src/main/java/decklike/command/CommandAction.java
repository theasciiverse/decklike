package decklike.command;

import decklike.Game;
import decklike.world.World;
import org.checkerframework.checker.nullness.qual.Nullable;

public interface CommandAction {
    boolean onTrigger(Command command, @Nullable Game game, World world);
}

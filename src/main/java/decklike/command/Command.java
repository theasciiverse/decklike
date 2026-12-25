package decklike.command;

import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class Command {
    protected static final Logger LOGGER = LogManager.getLogger();

    public final String id;

    public final Object2DoubleMap<String> customData = new Object2DoubleOpenHashMap<>();
    public final Object2ObjectMap<String, String> customStringData = new Object2ObjectOpenHashMap<>();
    public final Object2ObjectMap<String, ParameterAction> parameters = new Object2ObjectOpenHashMap<>();

    public final CommandAction coreAction;

    public Command(String id, CommandAction coreAction) {
        this.id = id;
        this.coreAction = coreAction;

        appendBaseAttributes();
    }

    public Command(String id, CommandAction coreAction, ParameterAction... parameterActions) {
        this(id, coreAction);
        for(ParameterAction param : parameterActions) {
            this.parameters.put(param.getName(), param);
        }
    }

    protected void appendBaseAttributes() {
        /* Example code for later use.
        ParameterAction silent = new ParameterAction() {
            @Override
            public boolean onTrigger(Command command, List<String> values, Game game, World world) {
                if(values.isEmpty()) {
                    command.customData.put("silent", 1);
                } else {
                    if(values.get(0).equals("true")) {
                        command.customData.put("silent", 1);
                    } else if(values.get(0).equals("false")) {
                        command.customData.put("silent", 0);
                    } else {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public String getName() {return "silent";}
        };

        this.parameters.put(silent.getName(), silent);
         */
    }
}

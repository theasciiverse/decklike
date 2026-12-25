package decklike.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import decklike.Game;
import decklike.data.setting.*;
import decklike.entity.Card;
import decklike.entity.Entity;
import decklike.entity.EntityRegistry;
import decklike.option.GameSettings;
import decklike.world.World;
import it.unimi.dsi.fastutil.booleans.BooleanList;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.objects.*;
import org.apache.commons.rng.RestorableUniformRandomProvider;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class FileUtil {
    public static File gameDir = new File(".");
    public static File saveDir = new File(gameDir+"/session/");

    public static String lastMapScreenshot;

    private static final Gson GSON = new GsonBuilder()
            .enableComplexMapKeySerialization()
            .registerTypeAdapter(String.class, new NonEmptyStringSerializer())
            .registerTypeAdapter(File.class, new FileTypeAdapter())
            .registerTypeAdapter(ObjectList.class, new ObjectListDeserializer())
            .registerTypeAdapter(BooleanList.class, new BooleanListDeserializer())
            .registerTypeAdapter(ObjectSet.class, new ObjectSetDeserializer())
            .registerTypeAdapter(IntSet.class, new IntSetDeserializer())
            .registerTypeAdapter(IntList.class, new IntListDeserializer())
            .registerTypeAdapter(Int2IntMap.class, new Int2IntMapDeserializer())
            .registerTypeAdapter(Object2ObjectMap.class, new Object2ObjectMapDeserializer())
            .registerTypeAdapter(Object2DoubleMap.class, new Object2DoubleMapDeserializer())
            .registerTypeAdapter(RestorableUniformRandomProvider.class, new RandomTypeAdapter())
            .setPrettyPrinting()
            .create();

    private static BufferedReader acquireBufferedReader(File json) {
        try {
            FileInputStream fileInputStream = new FileInputStream(json);
            InputStreamReader inputStreamReader = new InputStreamReader(fileInputStream, StandardCharsets.UTF_8);

            return new BufferedReader(inputStreamReader);
        } catch(FileNotFoundException e) {throw new RuntimeException(e);}
    }

    /**
     *
     * @param world  The world to serialize.
     * @param auto If the saving is the result of an autosave.
     * @return If the world successfully saved. This does not represent an error but if the given conditions (such as autosave being disabled) deny
     * the save.
     */
    public static boolean saveWorld(World world, boolean auto) throws IOException {
        Game gameInstance = Game.getInstance();
        GameSettings gameSettings = null;
        if(gameInstance != null) {gameSettings = Game.getInstance().getSettings();}

        Files.createDirectories(Paths.get(FileUtil.saveDir+"/"+world.name)); //Create save directory if it doesn't exist.

        File toWrite =
                new File(saveDir+"/"+world.name+"/session.json");
        try(
                FileOutputStream stream = new SafeOutputStream(toWrite);
                Writer writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8)
        ) {
            GSON.toJson(world, writer);
        } catch(IOException e) {
            throw new RuntimeException(e);
        }

        //Save map screenshot.
        if(lastMapScreenshot == null) {return true;}
        toWrite =
                new File(saveDir+"/"+world.name+"/preview.txt");

        try(
                FileOutputStream stream = new SafeOutputStream(toWrite);
                Writer writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8)
        ) {
            writer.write(lastMapScreenshot);
        } catch(IOException e) {
            throw new RuntimeException(e);
        }

        return true;
    }

    public static World readWorld(File sessionDir) {
        World session = GSON.fromJson(acquireBufferedReader(new File(sessionDir+"/session.json")), World.class);
        session.postDeserialize();
        return session;
    }

    public static EntityRegistry readEntities() {
        File entities = Paths.get("./entities.txt").toFile(); //The player's own list wins over the game's.
        EntityRegistry reg = new EntityRegistry();


        try {
            BufferedReader reader = entities.exists() ?
                    new BufferedReader(new FileReader(entities, StandardCharsets.UTF_8)) :
                    new BufferedReader(new InputStreamReader(FileUtil.class.getResourceAsStream("/entities.txt"), StandardCharsets.UTF_8));
            reader.lines().iterator().forEachRemaining(line -> {
                String[] data = line.split(" ");
                List<Card> inventory = new ArrayList<>();
                for(int i = 2; i < data.length; i++) {
                    if(Integer.parseInt(data[i].substring(0, 1)) == 0) { //Jesters are plain 0s.
                        inventory.add(new Card(0, 0));
                    } else {
                        inventory.add(
                                Card.fromString(data[i])
                        );
                    }
                }
                Entity newEntity = new Entity(data[0], data[1], inventory);
                reg.registerEntity(newEntity);
            });
        } catch(IOException e) {
            throw new RuntimeException(e);
        }

        return reg;
    }

    public static ObjectArrayList<File> getSessionDirs() {
        ObjectArrayList<File> dirs = new ObjectArrayList<>();
        File[] files = saveDir.listFiles();
        if(files == null) {return dirs;} //Return if no sessions exist.

        for(File file : files) {
            File[] rFiles = file.listFiles();
            if(rFiles == null) {continue;}
            if(file.isDirectory() && Arrays.stream(rFiles).anyMatch(o -> o.getName().equals("session.json"))) {
                //Add directory if file is a directory and contains a session.json
                dirs.add(file);
            }
        }

        return dirs;
    }

    public static Gson getGSON() {return GSON;}
}

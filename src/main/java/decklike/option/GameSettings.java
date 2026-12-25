package decklike.option;

import decklike.assets.Language;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.ini4j.Ini;
import org.ini4j.Profile;
import org.ini4j.spi.BeanTool;

import java.io.File;
import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Collection;

public final class GameSettings {
    private transient final File settingsFile;
    public transient final byte MAX_AMBIENCE_CONCURRENT = 8;

    //If adding an option, be SURE to retain and make consistent the order of options and option names.
    @Option public Language language = Language.EN_GB;
    @Option public boolean cacheSounds = true;
    @Option public byte textSize = 28;
    @Option public byte masterVolume = 10;
    @Option public byte menuVolume = 10;
    @Option public byte miscVolume = 10;
    @Option public boolean firstLaunch = true;
    @Option public RangeFormat rangeFormat = RangeFormat.SUIT;
    @Option public boolean dotEmpty = false;

    //If adding an option name, be SURE to retain and make consistent the order of options and option names.
    //These option names are not the same as translation keys.
    @OptionName public final String LANGUAGENAME = "language";
    @OptionName public final String CACHESOUNDSNAME = "cache sounds";
    @OptionName public final String TEXTSIZENAME = "text size";
    @OptionName public final String MASTERVOLUMENAME = "master volume";
    @OptionName public final String MENUVOLUMENAME = "menu volume";
    @OptionName public final String MISCVOLUMENAME = "misc volume";
    @OptionName public final String FIRSTLAUNCHNAME = "first launch";
    @OptionName public final String RANGEFORMATNAME = "range format";
    @OptionName public final String DOTEMPTYNAME = "dot empty";

    public KeyList keys = new KeyList();

    @OptionCategory public final String ACCESSIBILITY = "accessibility";
    @OptionCategory public final String PERFORMANCE = "performance";
    @OptionCategory public final String AUDIO = "audio";
    @OptionCategory public final String KEYBINDS = "keybinds";

    @OptionCategory public final String TEMP = "temp";

    public GameSettings() {
        this.settingsFile = new File("options.ini");

        try {
            load();
            save();
        } catch(IOException e) {
            throw new RuntimeException(e);
        }
    }

    public GameSettings(boolean retainFirstLaunched) {
        this.firstLaunch = retainFirstLaunched;
        this.settingsFile = new File("options.ini");


        try {
            load();
            save();
        } catch(IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void save() throws IOException {
        Ini ini = new Ini(settingsFile);

        ini.remove(TEMP); //We no longer need this.

        ini.put(ACCESSIBILITY, LANGUAGENAME, language);
        ini.put(ACCESSIBILITY, RANGEFORMATNAME, rangeFormat);
        ini.put(ACCESSIBILITY, DOTEMPTYNAME, dotEmpty);

        ini.put(PERFORMANCE, CACHESOUNDSNAME, cacheSounds);

        ini.put(ACCESSIBILITY, TEXTSIZENAME, textSize);

        ini.put(AUDIO, MASTERVOLUMENAME, masterVolume);
        ini.put(AUDIO, MENUVOLUMENAME, menuVolume);
        ini.put(AUDIO, MISCVOLUMENAME, miscVolume);

        ini.put(ACCESSIBILITY, FIRSTLAUNCHNAME, firstLaunch);

        //Write all the keybinds
        try {
            char bind;
            for(Field field : keys.getClass().getFields()) {
                bind = (char)field.get(keys);
                ini.put(KEYBINDS, field.getName().toLowerCase(), bind == ' ' ? "SPACE" : bind);
                //Ini4j hates spaces, so we need an escape character written if it's a space.
            }
        } catch(IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        ini.store(); //Store values in file.
    }

    public void load() throws IOException {
        if(Files.notExists(settingsFile.toPath())) {
            //noinspection ResultOfMethodCallIgnored
            settingsFile.createNewFile();
            save();
            return;
        }

        @SuppressWarnings("MismatchedQueryAndUpdateOfCollection")
        Ini ini = new Ini(settingsFile);

        //Before we actually load settings, we need to be sure all the options are properly in the .ini. If not, set them to default.
        fillInMissing(ini);

        language = getSetting(ini, ACCESSIBILITY, LANGUAGENAME, Language.class);
        rangeFormat = getSetting(ini, ACCESSIBILITY, RANGEFORMATNAME, RangeFormat.class);
        dotEmpty = getSetting(ini, ACCESSIBILITY, DOTEMPTYNAME, boolean.class);

        cacheSounds = getSetting(ini, PERFORMANCE, CACHESOUNDSNAME, boolean.class);

        textSize = getSetting(ini, ACCESSIBILITY, TEXTSIZENAME, byte.class);

        masterVolume = getSetting(ini, AUDIO, MASTERVOLUMENAME, byte.class);
        menuVolume = getSetting(ini, AUDIO, MENUVOLUMENAME, byte.class);
        miscVolume = getSetting(ini, AUDIO, MISCVOLUMENAME, byte.class);

        firstLaunch = getSetting(ini, ACCESSIBILITY, FIRSTLAUNCHNAME, boolean.class);

        try { //Get the keybinds.
            for(Field field : keys.getClass().getFields()) {
                char val = ini.get(KEYBINDS, field.getName().toLowerCase(), char.class);
                if(val != BeanTool.getInstance().zero(char.class)) { //If the keybind is written in options.ini. Otherwise, do not overwrite default.
                    String bind = String.valueOf(ini.get(KEYBINDS, field.getName().toLowerCase(), String.class));
                    field.set(keys, bind.equals("SPACE") ? ' ' : bind.charAt(0));
                }
            }
        } catch(IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private void fillInMissing(Ini ini) {
        //Get all the options and option names.
        final ObjectList<Field> OPTIONS = new ObjectArrayList<>();
        final ObjectList<Field> OPTIONNAMES = new ObjectArrayList<>();
        for(Field field : this.getClass().getDeclaredFields()) {
            if(field.isAnnotationPresent(Option.class)) {
                OPTIONS.add(field);
            } else if(field.isAnnotationPresent(OptionName.class)) {
                OPTIONNAMES.add(field);
            }
        }
        if(OPTIONS.size() != OPTIONNAMES.size()) { //Be sure option and option names are equal.
            LogManager.getRootLogger().log(Level.ERROR, "More or less options than option names? {} != {}", OPTIONS.size(), OPTIONNAMES.size());
        }

        //Put the default options in the ini if they don't exist.
        Field optionName;
        Field option;
        String optionNameString;
        Collection<Profile.Section> values = ini.values();
        boolean contained = false;
        for(int i = 0; i < OPTIONS.size(); i++) {
            try {
                optionName = OPTIONNAMES.get(i);
                optionName.setAccessible(true);
                optionNameString = (String)optionName.get(this);
                for(Profile.Section value : values) {
                    if(value.get(optionNameString) != null) {
                        contained = true;
                        break;
                    }
                }
                if(!contained) {
                    option = OPTIONS.get(i);
                    option.setAccessible(true);
                    ini.put(TEMP, optionNameString, option.get(this));
                }
                contained = false;
            } catch(IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        try {
            ini.store();
        } catch(IOException e) {
            throw new RuntimeException(e);
        }
    }

    public <T> T getSetting(Ini ini, String sectionName, String optionName, Class<T> clazz) {
        if(!ini.containsKey(TEMP)) { //No temps, no problem.
            return ini.get(sectionName, optionName, clazz);
        }
        Profile.Section sec = ini.get(sectionName);
        if(sec != null && sec.get(optionName) != null) {
            if(sec.get(optionName) != null) {
                return ini.get(sectionName, optionName, clazz);
            }
        }
        return ini.get(TEMP, optionName, clazz); //If cannot find, return from the TEMP category.
    }

    public void reset() throws IOException {
        if(settingsFile.isDirectory() || !settingsFile.delete()) {
            throw new RuntimeException("Fatal. Illegal deletion attempted.");
        }

        GameSettings defaultSettings = new GameSettings(firstLaunch);
        load();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    private @interface OptionCategory {}

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    private @interface OptionName {}

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    private @interface Option {}
}

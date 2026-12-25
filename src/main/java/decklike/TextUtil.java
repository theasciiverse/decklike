package decklike;

import decklike.assets.Language;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;
import it.unimi.dsi.fastutil.shorts.ShortList;
import org.apache.commons.rng.UniformRandomProvider;
import org.apache.commons.rng.simple.RandomSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.MissingResourceException;
import java.util.Random;

public class TextUtil {
    private static final Logger LOGGER = LogManager.getLogger();

    public static final int NUMBER_CHARACTER_START = 48;

    public static final char[] superscriptSmall = new char[]{
            'ᵃ','ᵇ','ᶜ','ᵈ','ᵉ','ᶠ','ᵍ','ʰ','ᶤ','ʲ','ᵏ','ˡ','ᵐ','ᶰ','ᵒ','ᵖ','ᵟ','ʳ','ˢ','ᵗ','ᵘ','ᵛ','ᵂ','ˣ','ʸ','ᶻ'
    };

    public static String translate(String key) {
        try {
            return Game.getInstance().getSettings().language.bundle.getString(key);
        } catch(NullPointerException|MissingResourceException e) {
            try { //Try again in English.
                return Language.EN_GB.bundle.getString(key);
            } catch(NullPointerException|MissingResourceException e2) {
                return key; //Return the translation key if all else fails.
            }
        }
    }

    public static String translate(String key, String[] strings) {
        try {
            String base = TextUtil.translate(key);

            //Immediately return if there are no listed keys. As then, there should also be no brackets.
            if(strings == null || strings.length == 0) {return base;}

            ShortList startBracketPositions = new ShortArrayList();
            ShortList endBracketPositions = new ShortArrayList();


            //Acquire bracket positions.
            for(int i = 0; i < base.length(); i++) {
                if(base.charAt(i) == '{') {
                    startBracketPositions.add((short)i);
                } else if(base.charAt(i) == '}') {
                    endBracketPositions.add((short)i);
                }
            }
            //Parse the values in brackets, and replace them.
            String parsed = base;
            String param;
            String dataVal;
            int paramVal;
            for(int i = 0; i < startBracketPositions.size(); i++) {
                param = base.substring(startBracketPositions.getShort(i), endBracketPositions.getShort(i)+1); //The
                // brackets param for customData[] to acquire. Includes brackets.
                paramVal = Integer.parseInt(param.substring(1, param.length()-1)); //The customData[] index to acquire.
                dataVal = strings[paramVal];
                parsed = parsed.replace(param, "`"+dataVal+"`");
            }
            return parsed;
        } catch(NullPointerException|MissingResourceException e) {
            LogManager.getRootLogger().warn("Key could not be translated: {}! Likely, no value for the key exists.", key);
            return key;
        }
    }

    public static String translate(String key, char[] chars) {
        try {
            String base = TextUtil.translate(key);

            //Immediately return if there are no listed keys. As then, there should also be no brackets.
            if(chars == null || chars.length == 0) {return base;}

            ShortList startBracketPositions = new ShortArrayList();
            ShortList endBracketPositions = new ShortArrayList();


            //Acquire bracket positions.
            for(int i = 0; i < base.length(); i++) {
                if(base.charAt(i) == '{') {
                    startBracketPositions.add((short)i);
                } else if(base.charAt(i) == '}') {
                    endBracketPositions.add((short)i);
                }
            }
            //Parse the values in brackets, and replace them.
            String parsed = base;
            String param;
            String dataVal;
            int paramVal;
            for(int i = 0; i < startBracketPositions.size(); i++) {
                param = base.substring(startBracketPositions.getShort(i), endBracketPositions.getShort(i)+1); //The
                // brackets param for customData[] to acquire. Includes brackets.
                paramVal = Integer.parseInt(param.substring(1, param.length()-1)); //The customData[] index to acquire.
                dataVal = String.valueOf(chars[paramVal]);
                parsed = parsed.replace(param, "`"+dataVal+"`");
            }
            return parsed;
        } catch(NullPointerException|MissingResourceException e) {
            LogManager.getRootLogger().warn("Key could not be translated: {}! Likely, no value for the key exists.", key);
            return key;
        }
    }

    public static List<String> fitText(String str, short width) {
        str = str.trim();

        StringBuilder formatting = new StringBuilder();
        //Format string to fit width.
        for(char c : str.toCharArray()) {
            formatting.append(c);
            String lastLine = formatting.substring(Math.max(0, formatting.lastIndexOf("\n")));
            if(lastLine.length() > width) {
                int lastSpace = formatting.lastIndexOf(" ");
                formatting.insert(lastSpace+1, "\n");
            }
        }
        return new ArrayList<>(List.of(formatting.toString().split("\n")));
    }

    public static boolean startsUpperCase(String str) {
        String first = String.valueOf(str.charAt(0));
        return first.equals(first.toUpperCase());
    }

    public static String startUpperCase(String str) {
        return str.substring(0, 1).toUpperCase()+str.substring(1);
    }

    public static long parseSeed(String seed) {
        if(seed.isEmpty()) {
            return new Random().nextLong();
        } else if(seed.matches("\\d+")) {
            return Long.parseLong(seed); //All numbers.
        } else { //Letters, too.
            seed = seed.substring(0, 1).repeat(3)+seed.substring(1);
            long longSeed = 0;
            for(char c : seed.toCharArray()) {
                longSeed = 31L*longSeed+c;
            }
            return longSeed;
        }
    }

    /**
     * @param seed   The seed by which to generate the syllables.
     * @param origin The inclusive minimum bound for the character count.
     * @param bound  The exclusive maximum bound for the character count.
     * @return A random series of consonant-vowel pairs, which halts when the final character meets the provided bound.
     */
    public static String randomSyllables(long seed, int origin, int bound) {
        char[] vowels = new char[]{'a', 'i', 'u', 'e', 'o'};
        char[] consonants = new char[]{'b', 'd', 'f', 'g', 'h', 'j', 'k', 'l', 'm', 'n', 'p', 'q', 'r', 't', 'v', 'w'
                , 'x', 'y', 'z'};
        UniformRandomProvider rand = RandomSource.ISAAC.create(seed);
        StringBuilder word = new StringBuilder();

        int lastSpace = 0;
        int limit = rand.nextInt(origin, bound);
        for(int i = 0; word.length() < limit; i++) {
            if(word.length()-lastSpace > 1 && word.length() < limit-2 && rand.nextInt(8) == 0) {
                word.append(' ');
                lastSpace = word.length();
            } else if(i%2 == 0) {
                word.append(vowels[rand.nextInt(vowels.length)]);
                if(rand.nextInt(7) == 0) {word.append(vowels[rand.nextInt(vowels.length)]);}
            } //If even, vowel, and possibly another vowel.
            else {word.append(consonants[rand.nextInt(consonants.length)]);} //If odd, consonant.
        }
        return word.toString().trim();
    }

    public static String standardDateFormat() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy-HH.mm.ss"));
    }

    public static String applyCrippledScientificNotation(long toNotate) {
        boolean isPositive = Math.abs(toNotate)==toNotate;
        long absNum = Math.abs(toNotate);

        if(absNum < 1000) {return String.valueOf(toNotate);}
        else if(absNum > 999999999999999999L) {return (isPositive ? "" : "-")+"9.9O";}

        char[] parsed = String.valueOf(absNum).toCharArray();
        StringBuilder notated = new StringBuilder(isPositive ? "" : "-");
        notated.append(parsed[0]);
        if(parsed[1] != 48) { //If next digit is zero, don't include decimal, as we're rounding to two decimal points.
            notated.append('.');
            notated.append(parsed[1]);
        }
        //Add the total number of digits, up to 'o' (11), starting at 'a' for a value of '4.'
        notated.append(superscriptSmall[(Math.min(11, parsed.length-4))]);

        //If at the end of the day, the notation is somehow longer, don't. Prefer the original value in this if equal.
        String originalVal = String.valueOf(toNotate);
        if(notated.length() >= originalVal.length()) {return originalVal;}

        return notated.toString();
    }

    public static boolean stringBool2Bool(String bool) {
        bool = bool.toLowerCase().strip().trim();
        if(bool.equals("true") || bool.equals("1")) {
            return true;
        } else if(bool.equals("false") || bool.equals("0")) {
            return false;
        }
        LOGGER.warn("Expected boolean value. Received \"{}\". Interpreting as `false`...", bool);
        return false;
    }
}

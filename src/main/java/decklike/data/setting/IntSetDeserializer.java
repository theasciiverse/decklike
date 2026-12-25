package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;

import java.lang.reflect.Type;
import java.util.LinkedHashSet;
import java.util.Set;

public class IntSetDeserializer implements JsonDeserializer<IntSet> { //Probably broken.
    @Override
    public IntSet deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        Set<Type> set = context.deserialize(json.getAsJsonArray(), LinkedHashSet.class);

        IntSet intSet = new IntOpenHashSet();
        for(Object i : set) {
            intSet.add(((Double)i).intValue());
        }
        return intSet;
    }
}

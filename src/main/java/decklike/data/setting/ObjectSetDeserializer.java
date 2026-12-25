package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSet;

import java.lang.reflect.Type;
import java.util.LinkedHashSet;
import java.util.Set;

public class ObjectSetDeserializer implements JsonDeserializer<ObjectSet<Type>> { //Probably broken.
    @Override
    public ObjectSet<Type> deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        Set<Type> set = context.deserialize(json.getAsJsonArray(), LinkedHashSet.class);
        return new ObjectOpenHashSet<>(set);
    }
}

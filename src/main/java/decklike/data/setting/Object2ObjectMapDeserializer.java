package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.Map;

public class Object2ObjectMapDeserializer implements JsonDeserializer<Object2ObjectMap<Type, Type>> { //Probably broken.
    @Override
    public Object2ObjectMap<Type, Type> deserialize(JsonElement json, Type typeOfT,
                                                    JsonDeserializationContext context) throws JsonParseException {
        Map<Type, Type> map = context.deserialize(json.getAsJsonObject(), LinkedHashMap.class);
        return new Object2ObjectOpenHashMap<>(map);
    }
}

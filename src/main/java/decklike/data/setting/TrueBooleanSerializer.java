package decklike.data.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import java.lang.reflect.Type;

public class TrueBooleanSerializer implements JsonSerializer<Boolean> { //Unused
    @Override
    public JsonElement serialize(Boolean src, Type typeOfSrc, JsonSerializationContext context) {
        return src == null || src.equals(false) ? null : new JsonPrimitive(src);
    }
}

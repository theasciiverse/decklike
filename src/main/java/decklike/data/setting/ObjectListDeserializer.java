package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class ObjectListDeserializer implements JsonDeserializer<ObjectList<Type>> { //Probably broken.
    @Override
    public ObjectList<Type> deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        List<Type> list = context.deserialize(json.getAsJsonArray(), ArrayList.class);
        return new ObjectArrayList<>(list);
    }
}

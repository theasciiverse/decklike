package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;

import java.lang.reflect.Type;
import java.util.List;

public class IntListDeserializer implements JsonDeserializer<IntList> { //Probably broken.
    @Override
    public IntList deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        List<Type> list = context.deserialize(json.getAsJsonArray(), List.class);

        IntList intList = new IntArrayList();
        for(Object i : list) {
            intList.add(((Double)i).intValue());
        }
        return intList;
    }
}

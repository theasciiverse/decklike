package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.booleans.BooleanList;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class BooleanListDeserializer implements JsonDeserializer<BooleanList> { //Probably broken.
    @Override
    public BooleanList deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        List<Boolean> list = context.deserialize(json.getAsJsonArray(), ArrayList.class);
        return new BooleanArrayList(list);
    }
}

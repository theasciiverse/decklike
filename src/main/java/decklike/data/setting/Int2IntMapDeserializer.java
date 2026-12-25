package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import decklike.data.FileUtil;
import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap;

import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.Map;

public class Int2IntMapDeserializer implements JsonDeserializer<Int2IntMap> { //Probably broken.
    @Override
    public Int2IntMap deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        Map<String, Double> map = FileUtil.getGSON().fromJson(json, LinkedHashMap.class);
        Int2IntMap map2 = new Int2IntLinkedOpenHashMap();
        int key;
        double value;
        for(Map.Entry<String, Double> entry : map.entrySet()) {
            key = Integer.parseInt(entry.getKey());
            value = entry.getValue();
            map2.put(key, (int)value);
        }
        return map2;
    }
}

package decklike.data.setting;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import decklike.data.FileUtil;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleOpenHashMap;

import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.Map;

public class Object2DoubleMapDeserializer implements JsonDeserializer<Object2DoubleMap<Object>> { //Probably broken.
    @Override
    public Object2DoubleMap<Object> deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        Map<Object, Double> map = FileUtil.getGSON().fromJson(json, LinkedHashMap.class);
        Object2DoubleMap<Object> map2 = new Object2DoubleOpenHashMap<>();
        for(Map.Entry<Object, Double> entry : map.entrySet()) {
            map2.put(FileUtil.getGSON().fromJson(entry.getKey().toString(), String.class),
                    entry.getValue().doubleValue());
        }
        return map2;
    }
}

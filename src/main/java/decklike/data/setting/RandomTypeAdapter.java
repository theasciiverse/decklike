package decklike.data.setting;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.apache.commons.rng.RestorableUniformRandomProvider;
import org.apache.commons.rng.core.RandomProviderDefaultState;
import org.apache.commons.rng.simple.RandomSource;

import java.io.IOException;
import java.util.Base64;

public class RandomTypeAdapter extends TypeAdapter<RestorableUniformRandomProvider> {
    @Override
    public void write(JsonWriter out, RestorableUniformRandomProvider rand) throws IOException {
        out.beginObject();
        if(rand != null) {
            out.name("state").value(Base64.getEncoder().encodeToString(((RandomProviderDefaultState)rand.saveState()).getState()));
        }
        out.endObject();
    }

    @Override
    public RestorableUniformRandomProvider read(JsonReader in) {
        JsonObject obj = JsonParser.parseReader(in).getAsJsonObject();

        RestorableUniformRandomProvider rand = RandomSource.ISAAC.create();
        rand.restoreState(new RandomProviderDefaultState(Base64.getDecoder().decode(obj.get("state").getAsString())));
        return rand;
    }
}
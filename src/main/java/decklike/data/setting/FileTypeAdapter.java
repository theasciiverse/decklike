package decklike.data.setting;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.File;
import java.io.IOException;

public class FileTypeAdapter extends TypeAdapter<File> { //This shouldn't ever be used, but it prevents crashing.
    @Override
    public void write(JsonWriter out, File file) throws IOException {
        out.beginObject();
        out.name("path").value(file.getPath());
        out.endObject();
    }

    @Override
    public File read(JsonReader in) {
        JsonObject obj = JsonParser.parseReader(in).getAsJsonObject();

        return new File(obj.get("path").getAsString());
    }
}
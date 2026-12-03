package net.minecraft.util;

import com.google.gson.JsonElement;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import java.io.Reader;
import java.io.StringReader;

/**
 * Kiln's stand-in for {@code StrictJsonParser}: JSON read by the standard's rules, with nothing after the value
 * (Presence Footsteps reads its acoustics and block maps this way, D-327).
 */
public class StrictJsonParser {
    private static final com.google.gson.TypeAdapter<JsonElement> ELEMENTS = new com.google.gson.Gson().getAdapter(JsonElement.class);

    public StrictJsonParser() {}

    public static JsonElement parse(Reader reader) {
        try {
            JsonReader json = new JsonReader(reader);
            json.setStrictness(Strictness.STRICT);
            JsonElement value = ELEMENTS.read(json);
            if (json.peek() != com.google.gson.stream.JsonToken.END_DOCUMENT) {
                throw new com.google.gson.JsonSyntaxException("more after the JSON value");
            }
            return value;
        } catch (java.io.IOException e) {
            throw new com.google.gson.JsonIOException(e);
        }
    }

    public static JsonElement parse(String text) {
        return parse(new StringReader(text));
    }
}

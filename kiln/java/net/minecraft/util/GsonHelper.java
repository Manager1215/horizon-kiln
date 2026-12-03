package net.minecraft.util;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Kiln's stand-in for {@code GsonHelper}: the game's reading of JSON members, each a value or, for a member that is
 * missing or of another type, a {@link JsonSyntaxException} in the game's words (D-254: AmbientSounds reads its sound
 * engine's ids through {@code convertToString}).
 */
public class GsonHelper {
    private static final Gson GSON = new Gson();

    public GsonHelper() {}

    public static boolean isStringValue(JsonObject json, String name) {
        return isValidPrimitive(json, name) && json.getAsJsonPrimitive(name).isString();
    }

    public static boolean isNumberValue(JsonObject json, String name) {
        return isValidPrimitive(json, name) && json.getAsJsonPrimitive(name).isNumber();
    }

    public static boolean isBooleanValue(JsonObject json, String name) {
        return isValidPrimitive(json, name) && json.getAsJsonPrimitive(name).isBoolean();
    }

    private static boolean isValidPrimitive(JsonObject json, String name) {
        return isValidNode(json, name) && json.get(name).isJsonPrimitive();
    }

    public static boolean isValidNode(JsonObject json, String name) {
        return json != null && json.get(name) != null;
    }

    private static String typeOf(JsonElement element) {
        String s = String.valueOf(element);
        s = s.length() > 10 ? s.substring(0, 10) + "..." : s;
        if (element == null) {
            return "null (missing)";
        }
        if (element.isJsonNull()) {
            return "null (json)";
        }
        if (element.isJsonArray()) {
            return "an array (" + s + ")";
        }
        if (element.isJsonObject()) {
            return "an object (" + s + ")";
        }
        if (element.isJsonPrimitive()) {
            JsonPrimitive p = element.getAsJsonPrimitive();
            if (p.isNumber()) {
                return "a number (" + s + ")";
            }
            if (p.isBoolean()) {
                return "a boolean (" + s + ")";
            }
        }
        return s;
    }

    private static JsonSyntaxException expected(String name, String what, JsonElement found) {
        return new JsonSyntaxException("Expected " + name + " to be " + what + ", was " + typeOf(found));
    }

    private static JsonElement member(JsonObject json, String name, String what) {
        JsonElement element = json.get(name);
        if (element == null) {
            throw new JsonSyntaxException("Missing " + name + ", expected to find " + what);
        }
        return element;
    }

    public static String convertToString(JsonElement json, String name) {
        if (json != null && json.isJsonPrimitive()) {
            return json.getAsString();
        }
        throw expected(name, "a string", json);
    }

    public static String getAsString(JsonObject json, String name) {
        return convertToString(member(json, name, "a string"), name);
    }

    public static String getAsString(JsonObject json, String name, String fallback) {
        return json.has(name) ? convertToString(json.get(name), name) : fallback;
    }

    private static boolean convertToBoolean(JsonElement json, String name) {
        if (json != null && json.isJsonPrimitive()) {
            return json.getAsBoolean();
        }
        throw expected(name, "a Boolean", json);
    }

    public static boolean getAsBoolean(JsonObject json, String name) {
        return convertToBoolean(member(json, name, "a Boolean"), name);
    }

    public static boolean getAsBoolean(JsonObject json, String name, boolean fallback) {
        return json.has(name) ? convertToBoolean(json.get(name), name) : fallback;
    }

    private static JsonPrimitive number(JsonElement json, String name, String what) {
        if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
            return json.getAsJsonPrimitive();
        }
        throw expected(name, what, json);
    }

    public static double getAsDouble(JsonObject json, String name) {
        return number(member(json, name, "a Double"), name, "a Double").getAsDouble();
    }

    public static float convertToFloat(JsonElement json, String name) {
        return number(json, name, "a Float").getAsFloat();
    }

    public static float getAsFloat(JsonObject json, String name) {
        return convertToFloat(member(json, name, "a Float"), name);
    }

    public static long getAsLong(JsonObject json, String name) {
        return number(member(json, name, "a Long"), name, "a Long").getAsLong();
    }

    public static long getAsLong(JsonObject json, String name, long fallback) {
        return json.has(name) ? number(json.get(name), name, "a Long").getAsLong() : fallback;
    }

    public static int getAsInt(JsonObject json, String name) {
        return number(member(json, name, "a Int"), name, "a Int").getAsInt();
    }

    public static int getAsInt(JsonObject json, String name, int fallback) {
        return json.has(name) ? number(json.get(name), name, "a Int").getAsInt() : fallback;
    }

    public static JsonObject convertToJsonObject(JsonElement json, String name) {
        if (json != null && json.isJsonObject()) {
            return json.getAsJsonObject();
        }
        throw expected(name, "a JsonObject", json);
    }

    public static JsonObject getAsJsonObject(JsonObject json, String name) {
        return convertToJsonObject(member(json, name, "a JsonObject"), name);
    }

    public static JsonObject getAsJsonObject(JsonObject json, String name, JsonObject fallback) {
        return json.has(name) ? convertToJsonObject(json.get(name), name) : fallback;
    }

    public static JsonArray convertToJsonArray(JsonElement json, String name) {
        if (json != null && json.isJsonArray()) {
            return json.getAsJsonArray();
        }
        throw expected(name, "a JsonArray", json);
    }

    public static JsonArray getAsJsonArray(JsonObject json, String name) {
        return convertToJsonArray(member(json, name, "a JsonArray"), name);
    }

    public static JsonArray getAsJsonArray(JsonObject json, String name, JsonArray fallback) {
        return json.has(name) ? convertToJsonArray(json.get(name), name) : fallback;
    }

    public static <T> T getAsObject(JsonObject json, String name, JsonDeserializationContext context,
            Class<? extends T> type) {
        return context.deserialize(member(json, name, name), type);
    }

    public static <T> T getAsObject(JsonObject json, String name, T fallback, JsonDeserializationContext context,
            Class<? extends T> type) {
        return json.has(name) ? context.deserialize(json.get(name), type) : fallback;
    }

    public static <T> T fromJson(Gson gson, Reader reader, Class<T> type) {
        try {
            JsonReader in = new JsonReader(reader);
            in.setStrictness(Strictness.LENIENT);
            T value = gson.getAdapter(type).read(in);
            if (value == null) {
                throw new JsonParseException("JSON data was null or empty");
            }
            return value;
        } catch (IOException e) {
            throw new JsonParseException(e);
        }
    }

    public static <T> T fromJson(Gson gson, String json, Class<T> type) {
        return fromJson(gson, new StringReader(json), type);
    }

    public static JsonObject parse(String json) {
        return parse(new StringReader(json));
    }

    public static JsonObject parse(Reader reader) {
        return fromJson(GSON, reader, JsonObject.class);
    }

    /** As the game writes JSON for a stable text: members in name order. */
    public static String toStableString(JsonElement json) {
        StringWriter out = new StringWriter();
        try {
            writeValue(new JsonWriter(out), json, Comparator.naturalOrder());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out.toString();
    }

    public static void writeValue(JsonWriter writer, JsonElement json, Comparator<String> order) throws IOException {
        if (json == null || json.isJsonNull()) {
            writer.nullValue();
        } else if (json.isJsonPrimitive()) {
            JsonPrimitive p = json.getAsJsonPrimitive();
            if (p.isNumber()) {
                writer.value(p.getAsNumber());
            } else if (p.isBoolean()) {
                writer.value(p.getAsBoolean());
            } else {
                writer.value(p.getAsString());
            }
        } else if (json.isJsonArray()) {
            writer.beginArray();
            for (JsonElement e : json.getAsJsonArray()) {
                writeValue(writer, e, order);
            }
            writer.endArray();
        } else {
            writer.beginObject();
            List<Map.Entry<String, JsonElement>> entries = new ArrayList<>(json.getAsJsonObject().entrySet());
            if (order != null) {
                entries.sort(Map.Entry.comparingByKey(order));
            }
            for (Map.Entry<String, JsonElement> e : entries) {
                writer.name(e.getKey());
                writeValue(writer, e.getValue(), order);
            }
            writer.endObject();
        }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static net.minecraft.core.Holder<net.minecraft.world.item.Item> getAsItem(com.google.gson.JsonObject p0, java.lang.String p1) { kiln.Missing.called("net.minecraft.util.GsonHelper.getAsItem"); return kiln.Constants.nothing(net.minecraft.core.Holder.class); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static double getAsDouble(com.google.gson.JsonObject p0, java.lang.String p1, double p2) { kiln.Missing.called("net.minecraft.util.GsonHelper.getAsDouble"); return 0.0; }
    // End of what tools/kiln-stubs.py generated.
}

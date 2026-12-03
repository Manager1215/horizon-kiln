package kiln;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.Person;

/**
 * What Fabric Loader's {@code ModMetadata} reads from a fabric.mod.json beside its id and name (D-253): the authors and
 * contributors, contact, license, {@code provides}, environment, dependencies and the {@code custom} values (a mod's
 * own keys that its mixin plugin reads: FerriteCore's, LambDynamicLights', Voxy's). Each is empty where the file
 * hasn't it, never null, as in Fabric.
 */
public final class ModJson {
    private ModJson() {}

    /** The strings of {@code key}: one string or an array of them (a license, {@code provides}). */
    static List<String> strings(JsonObject json, String key) {
        JsonElement e = json.get(key);
        List<String> found = new ArrayList<>();
        if (e != null && e.isJsonPrimitive()) {
            found.add(e.getAsString());
        } else if (e instanceof JsonArray a) {
            for (JsonElement x : a) {
                if (x.isJsonPrimitive()) {
                    found.add(x.getAsString());
                }
            }
        }
        return Collections.unmodifiableList(found);
    }

    /** The people of {@code key} ({@code authors}, {@code contributors}): each a name, or a name and contact. */
    static List<Person> people(JsonObject json, String key) {
        List<Person> found = new ArrayList<>();
        if (json.get(key) instanceof JsonArray a) {
            for (JsonElement x : a) {
                if (x.isJsonPrimitive()) {
                    found.add(person(x.getAsString(), ContactInformation.EMPTY));
                } else if (x instanceof JsonObject o && o.get("name") instanceof JsonPrimitive name) {
                    found.add(person(name.getAsString(), contact(o.get("contact"))));
                }
            }
        }
        return Collections.unmodifiableList(found);
    }

    static Person person(String name, ContactInformation contact) {
        return new Person() {
            @Override
            public String getName() {
                return name;
            }

            @Override
            public ContactInformation getContact() {
                return contact;
            }

            @Override
            public String toString() {
                return name;
            }
        };
    }

    /** A {@code contact} object: its string values by key ({@code homepage}, {@code sources}, {@code issues}). */
    static ContactInformation contact(JsonElement e) {
        if (!(e instanceof JsonObject o)) {
            return ContactInformation.EMPTY;
        }
        Map<String, String> map = new LinkedHashMap<>();
        o.entrySet().forEach(x -> {
            if (x.getValue().isJsonPrimitive()) {
                map.put(x.getKey(), x.getValue().getAsString());
            }
        });
        Map<String, String> read = Collections.unmodifiableMap(map);
        return new ContactInformation() {
            @Override
            public Optional<String> get(String key) {
                return Optional.ofNullable(read.get(key));
            }

            @Override
            public Map<String, String> asMap() {
                return read;
            }
        };
    }

    /** {@code environment}: {@code client}, {@code server}, else both ({@code *}, or none written). */
    static ModEnvironment environment(JsonObject json) {
        String e = json.get("environment") instanceof JsonPrimitive p ? p.getAsString() : "*";
        return switch (e) {
            case "client" -> ModEnvironment.CLIENT;
            case "server" -> ModEnvironment.SERVER;
            default -> ModEnvironment.UNIVERSAL;
        };
    }

    /** The mod's {@code depends}, {@code recommends}, {@code suggests}, {@code conflicts} and {@code breaks}. */
    static List<ModDependency> dependencies(JsonObject json) {
        List<ModDependency> found = new ArrayList<>();
        for (ModDependency.Kind kind : ModDependency.Kind.values()) {
            if (json.get(kind.name().toLowerCase(java.util.Locale.ROOT)) instanceof JsonObject deps) {
                for (Map.Entry<String, JsonElement> d : deps.entrySet()) {
                    List<String> any = new ArrayList<>();
                    if (d.getValue() instanceof JsonArray a) {
                        a.forEach(x -> any.add(x.isJsonPrimitive() ? x.getAsString() : "*"));
                    } else {
                        any.add(d.getValue().isJsonPrimitive() ? d.getValue().getAsString() : "*");
                    }
                    found.add(dependency(kind, d.getKey(), any));
                }
            }
        }
        return Collections.unmodifiableList(found);
    }

    private static ModDependency dependency(ModDependency.Kind kind, String id, List<String> any) {
        return new ModDependency() {
            @Override
            public Kind getKind() {
                return kind;
            }

            @Override
            public String getModId() {
                return id;
            }

            /** Met by one of its requirements (an array is "any of"), as Fabric reads them ({@link Versions#matches}). */
            @Override
            public boolean matches(Version version) {
                return any.isEmpty() || any.stream().anyMatch(r -> Versions.matches(r, version));
            }

            @Override
            public Collection<net.fabricmc.loader.api.metadata.version.VersionPredicate> getVersionRequirements() {
                return List.of();
            }

            @Override
            public List<net.fabricmc.loader.api.metadata.version.VersionInterval> getVersionIntervals() {
                return List.of();
            }

            @Override
            public String toString() {
                return kind.name().toLowerCase(java.util.Locale.ROOT) + " " + id + " " + String.join(" || ", any);
            }
        };
    }

    /** The {@code custom} object's values by key, in the file's order. */
    static Map<String, CustomValue> custom(JsonObject json) {
        Map<String, CustomValue> found = new LinkedHashMap<>();
        if (json.get("custom") instanceof JsonObject o) {
            o.entrySet().forEach(e -> found.put(e.getKey(), value(e.getValue())));
        }
        return Collections.unmodifiableMap(found);
    }

    /** A JSON value as Fabric's {@code CustomValue}: asking it for another type than its own is an error, as there. */
    public static CustomValue value(JsonElement e) {
        if (e instanceof JsonObject o) {
            Map<String, CustomValue> entries = new LinkedHashMap<>();
            o.entrySet().forEach(x -> entries.put(x.getKey(), value(x.getValue())));
            return new Obj(Collections.unmodifiableMap(entries));
        }
        if (e instanceof JsonArray a) {
            List<CustomValue> items = new ArrayList<>();
            a.forEach(x -> items.add(value(x)));
            return new Arr(Collections.unmodifiableList(items));
        }
        if (e instanceof JsonPrimitive p) {
            return new Value(p.isBoolean() ? CustomValue.CvType.BOOLEAN : p.isNumber() ? CustomValue.CvType.NUMBER
                    : CustomValue.CvType.STRING, p);
        }
        return new Value(CustomValue.CvType.NULL, null);
    }

    private static class Value implements CustomValue {
        private final CvType type;
        private final JsonPrimitive p;

        Value(CvType type, JsonPrimitive p) {
            this.type = type;
            this.p = p;
        }

        @Override
        public CvType getType() {
            return type;
        }

        private ClassCastException not(String what) {
            return new ClassCastException("can't convert " + type.name() + " to " + what);
        }

        @Override
        public CvObject getAsObject() {
            if (this instanceof CvObject o) {
                return o;
            }
            throw not("Object");
        }

        @Override
        public CvArray getAsArray() {
            if (this instanceof CvArray a) {
                return a;
            }
            throw not("Array");
        }

        @Override
        public String getAsString() {
            if (type != CvType.STRING) {
                throw not("String");
            }
            return p.getAsString();
        }

        @Override
        public Number getAsNumber() {
            if (type != CvType.NUMBER) {
                throw not("Number");
            }
            return p.getAsNumber();
        }

        @Override
        public boolean getAsBoolean() {
            if (type != CvType.BOOLEAN) {
                throw not("Boolean");
            }
            return p.getAsBoolean();
        }

        @Override
        public String toString() {
            return p == null ? "null" : p.toString();
        }
    }

    private static final class Obj extends Value implements CustomValue.CvObject {
        private final Map<String, CustomValue> entries;

        Obj(Map<String, CustomValue> entries) {
            super(CvType.OBJECT, null);
            this.entries = entries;
        }

        @Override
        public int size() {
            return entries.size();
        }

        @Override
        public boolean containsKey(String key) {
            return entries.containsKey(key);
        }

        @Override
        public CustomValue get(String key) {
            return entries.get(key);
        }

        @Override
        public Iterator<Map.Entry<String, CustomValue>> iterator() {
            return entries.entrySet().iterator();
        }

        @Override
        public String toString() {
            return entries.toString();
        }
    }

    private static final class Arr extends Value implements CustomValue.CvArray {
        private final List<CustomValue> items;

        Arr(List<CustomValue> items) {
            super(CvType.ARRAY, null);
            this.items = items;
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        public CustomValue get(int index) {
            return items.get(index);
        }

        @Override
        public Iterator<CustomValue> iterator() {
            return items.iterator();
        }

        @Override
        public String toString() {
            return items.toString();
        }
    }
}

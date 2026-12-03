package net.minecraft.network.chat;

import com.google.gson.JsonObject;

/**
 * Kiln's stand-in for {@code Component}: chat text, literal or translated, with a colour and styles. Horizon gets it
 * as vanilla's JSON ({@link #kiln$json}) and shows it in the player's language; {@link #getString} is English.
 */
public interface Component extends FormattedText, com.mojang.brigadier.Message {
    /** The text as the player reads it (in English, from the mods' own language files). */
    @Override
    String getString();

    /** Its text as one piece. */
    @Override
    default <T> java.util.Optional<T> visit(FormattedText.ContentConsumer<T> consumer) {
        return consumer.accept(getString());
    }

    /**
     * Kiln's own: the text as vanilla's JSON form, {@code {"translate":"...","color":"dark_red"}}. A component class of
     * a mod's own (Adventure's {@code WrappedComponent}, which hands every call to the game's component it converts
     * to) has none: its JSON is its copy's, with its siblings, as vanilla would serialize it from what it says.
     */
    default JsonObject kiln$json() {
        MutableComponent own = copy();
        if (own.getSiblings().isEmpty()) {
            for (Component sibling : getSiblings()) {
                own.append(sibling);
            }
        }
        return own.kiln$json();
    }

    static MutableComponent literal(String text) {
        return MutableComponent.kiln$literal(text);
    }

    /**
     * A component of an object (a sprite, a player's head): as the game's JSON ({@code {"object":"player","player":
     * {"name":"Steve"}}}), which Horizon's text draws (D-307: Chat Heads' head before a message). One Kiln can't write
     * is an empty text a mod can style and add to.
     */
    static MutableComponent object(net.minecraft.network.chat.contents.objects.ObjectInfo info) {
        JsonObject json = kiln$objectJson(info);
        return json == null ? literal("") : MutableComponent.kiln$object(json, "");
    }

    static MutableComponent object(net.minecraft.network.chat.contents.objects.ObjectInfo info, Component fallback) {
        JsonObject json = kiln$objectJson(info);
        if (json == null) {
            return literal(fallback == null ? "" : fallback.getString());
        }
        if (fallback != null) {
            json.add("fallback", fallback.kiln$json());
        }
        return MutableComponent.kiln$object(json, "");
    }

    /** Kiln's own: an object's JSON as the game writes it, or null for a kind Kiln doesn't know. */
    private static JsonObject kiln$objectJson(net.minecraft.network.chat.contents.objects.ObjectInfo info) {
        JsonObject json = new JsonObject();
        if (info instanceof net.minecraft.network.chat.contents.objects.PlayerSprite sprite && sprite.player() != null) {
            var profile = sprite.player();
            String name = profile.name().orElseGet(() -> {
                var partial = profile.partialProfile();
                return partial == null ? null : partial.name();
            });
            if (name == null || name.isEmpty()) {
                return null;
            }
            JsonObject player = new JsonObject();
            player.addProperty("name", name);
            json.addProperty("object", "player");
            json.add("player", player);
            json.addProperty("hat", sprite.hat());
            return json;
        }
        if (info instanceof net.minecraft.network.chat.contents.objects.AtlasSprite sprite && sprite.sprite() != null) {
            json.addProperty("object", "atlas");
            if (sprite.atlas() != null) {
                json.addProperty("atlas", sprite.atlas().toString());
            }
            json.addProperty("sprite", sprite.sprite().toString());
            return json;
        }
        return null;
    }

    static MutableComponent translatable(String key) {
        return MutableComponent.kiln$translatable(key, new Object[0]);
    }

    static MutableComponent translatable(String key, Object... args) {
        return MutableComponent.kiln$translatable(key, args);
    }

    /** A translation, or the fallback text when no language has the key (D-170: Mezz Config GUI's labels). */
    static MutableComponent translatableWithFallback(String key, String fallback) {
        return kiln.Language.has(key) ? translatable(key) : literal(fallback == null ? key : fallback);
    }

    static MutableComponent translatableWithFallback(String key, String fallback, Object... args) {
        return kiln.Language.has(key) ? translatable(key, args) : literal(fallback == null ? key : fallback);
    }

    static MutableComponent empty() {
        return MutableComponent.kiln$literal("");
    }
    /** What it holds before its style and siblings: a literal text or a translation. */
    default ComponentContents getContents() {
        return net.minecraft.network.chat.contents.PlainTextContents.create(getString());
    }

    /** Its style; a literal's or a translation's own, plain unless set. */
    default Style getStyle() {
        return Style.EMPTY;
    }

    /** A new component with its contents and style, that can be changed without changing this one. */
    default MutableComponent copy() {
        return MutableComponent.create(getContents()).setStyle(getStyle());
    }

    /** The components after its own text; none for a plain one. */
    default java.util.List<Component> getSiblings() {
        return java.util.List.of();
    }

    /** Its text and its siblings', without its style. */
    default MutableComponent plainCopy() {
        return MutableComponent.create(getContents());
    }

    /** It laid out to draw, each piece in its style. */
    default net.minecraft.util.FormattedCharSequence getVisualOrderText() {
        return net.minecraft.locale.Language.getInstance().getVisualOrder(this);
    }

    /** {@code text} as a plain component, an empty one for none (Just Enough Breeding's mob names, D-173). */
    static Component nullToEmpty(String text) {
        return text != null ? literal(text) : empty();
    }

    /** Its text, cut to {@code length} characters at most. */
    default String getString(int length) {
        String text = getString();
        return text.length() <= length ? text : text.substring(0, length);
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    default java.lang.String tryCollapseToString() { kiln.Missing.called("net.minecraft.network.chat.Component.tryCollapseToString"); return null; }
    default java.util.List<net.minecraft.network.chat.Component> toFlatList() { kiln.Missing.called("net.minecraft.network.chat.Component.toFlatList"); return new java.util.ArrayList<>(); }
    static net.minecraft.network.chat.MutableComponent translatableEscape(java.lang.String p0, java.lang.Object... p1) { kiln.Missing.called("net.minecraft.network.chat.Component.translatableEscape"); return null; }
    static net.minecraft.network.chat.MutableComponent keybind(java.lang.String p0) { kiln.Missing.called("net.minecraft.network.chat.Component.keybind"); return null; }
    static net.minecraft.network.chat.MutableComponent nbt(net.minecraft.util.CompilableString<net.minecraft.commands.arguments.NbtPathArgument.NbtPath> p0, boolean p1, boolean p2, java.util.Optional<net.minecraft.network.chat.Component> p3, net.minecraft.network.chat.contents.data.DataSource p4) { kiln.Missing.called("net.minecraft.network.chat.Component.nbt"); return null; }
    static net.minecraft.network.chat.MutableComponent score(net.minecraft.util.CompilableString<net.minecraft.commands.arguments.selector.EntitySelector> p0, java.lang.String p1) { kiln.Missing.called("net.minecraft.network.chat.Component.score"); return null; }
    static net.minecraft.network.chat.MutableComponent score(java.lang.String p0, java.lang.String p1) { kiln.Missing.called("net.minecraft.network.chat.Component.score"); return null; }
    static net.minecraft.network.chat.MutableComponent selector(net.minecraft.util.CompilableString<net.minecraft.commands.arguments.selector.EntitySelector> p0, java.util.Optional<net.minecraft.network.chat.Component> p1) { kiln.Missing.called("net.minecraft.network.chat.Component.selector"); return null; }
    static net.minecraft.network.chat.Component translationArg(java.util.Date p0) { kiln.Missing.called("net.minecraft.network.chat.Component.translationArg"); return kiln.Constants.nothing(net.minecraft.network.chat.Component.class); }
    static net.minecraft.network.chat.Component translationArg(com.mojang.brigadier.Message p0) { kiln.Missing.called("net.minecraft.network.chat.Component.translationArg"); return kiln.Constants.nothing(net.minecraft.network.chat.Component.class); }
    static net.minecraft.network.chat.Component translationArg(java.util.UUID p0) { kiln.Missing.called("net.minecraft.network.chat.Component.translationArg"); return kiln.Constants.nothing(net.minecraft.network.chat.Component.class); }
    static net.minecraft.network.chat.Component translationArg(net.minecraft.resources.Identifier p0) { kiln.Missing.called("net.minecraft.network.chat.Component.translationArg"); return kiln.Constants.nothing(net.minecraft.network.chat.Component.class); }
    static net.minecraft.network.chat.Component translationArg(net.minecraft.world.level.ChunkPos p0) { kiln.Missing.called("net.minecraft.network.chat.Component.translationArg"); return kiln.Constants.nothing(net.minecraft.network.chat.Component.class); }
    // End of what tools/kiln-stubs.py generated.
}

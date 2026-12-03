package net.minecraft.commands.arguments;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * Kiln's stand-in for {@code StringRepresentableArgument}: one value of an enum, typed by its serialized name, as the
 * game's ({@code /season set summer} of Serene Seasons, D-315). A subclass gives the enum's values; the codec is kept
 * but the name is matched against the values directly.
 */
public class StringRepresentableArgument<T extends Enum<T> & StringRepresentable> implements ArgumentType<T> {
    private static final DynamicCommandExceptionType ERROR_INVALID_VALUE =
            new DynamicCommandExceptionType(value -> Component.translatable("argument.enum.invalid", value));

    private final com.mojang.serialization.Codec<T> codec;
    private final Supplier<T[]> values;

    protected StringRepresentableArgument(com.mojang.serialization.Codec<T> codec, Supplier<T[]> values) {
        this.codec = codec;
        this.values = values;
    }

    protected StringRepresentableArgument() {
        this(null, null);
    }

    @Override
    public T parse(StringReader reader) throws CommandSyntaxException {
        String name = reader.readUnquotedString();
        if (values != null) {
            for (T value : values.get()) {
                if (value.getSerializedName().equals(name)) {
                    return value;
                }
            }
        }
        throw ERROR_INVALID_VALUE.createWithContext(reader, name);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (values != null) {
            String typed = builder.getRemaining().toLowerCase(java.util.Locale.ROOT);
            for (T value : values.get()) {
                if (value.getSerializedName().startsWith(typed)) {
                    builder.suggest(value.getSerializedName());
                }
            }
        }
        return builder.buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return values == null ? java.util.List.of()
                : Arrays.stream(values.get()).map(StringRepresentable::getSerializedName).limit(2).toList();
    }
}

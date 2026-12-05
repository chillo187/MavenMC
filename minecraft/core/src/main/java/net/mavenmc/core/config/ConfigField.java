package net.mavenmc.core.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Field helper for config codecs.
 *
 * <p>Unlike {@code Codec.optionalFieldOf(name, default)}, which omits values equal to the default when
 * writing, a config field is always written, so players see every option in the file. When reading, a
 * missing field falls back to the default and an invalid value is an error.
 */
public final class ConfigField {
    private ConfigField() {
    }

    public static <A> MapCodec<A> of(Codec<A> codec, String name, A defaultValue) {
        return codec.optionalFieldOf(name).xmap(value -> value.orElse(defaultValue), Optional::of);
    }

    /**
     * Codec for an enum stored by constant name. Reading ignores case; an unknown name is an error that lists
     * the allowed values.
     */
    public static <E extends Enum<E>> Codec<E> enumCodec(Class<E> type) {
        E[] values = type.getEnumConstants();
        return Codec.STRING.comapFlatMap(name -> {
            for (E value : values) {
                if (value.name().equalsIgnoreCase(name)) {
                    return DataResult.success(value);
                }
            }
            return DataResult.error(() -> "unknown value '" + name + "', allowed: " + Arrays.toString(values));
        }, value -> value.name().toLowerCase(Locale.ROOT));
    }
}

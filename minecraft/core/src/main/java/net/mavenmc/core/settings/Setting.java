package net.mavenmc.core.settings;

import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * One option of a config, as shown in the True settings screen.
 *
 * <p>A setting reads its value from the config object and creates a changed copy (configs are immutable
 * records). Texts come from translation keys derived from the mod id and the setting key:
 * {@code <modId>.config.<key>} (label) and {@code <modId>.config.<key>.tooltip} (optional description).
 * Value validation stays in the config codec; the settings screen checks every edit against it.
 *
 * @param <T> type of the config object
 */
public sealed interface Setting<T> {
    /** Unique key inside the config, usually the JSON field name. */
    String key();

    /** Category key; the label is {@code <modId>.config.category.<category>}. */
    String category();

    /** Whether a change only takes effect after restarting the game (or server). */
    boolean requiresRestart();

    /** The current value of this setting in {@code config}. */
    Object value(T config);

    /** Copy of {@code config} with this setting taken from {@code source}. */
    T copyFrom(T config, T source);

    /** Whether this setting has different values in the two configs. */
    default boolean differs(T a, T b) {
        return !Objects.equals(value(a), value(b));
    }

    /** On/off switch. */
    record Toggle<T>(String key, String category, boolean requiresRestart,
                     Function<T, Boolean> getter, BiFunction<T, Boolean, T> setter) implements Setting<T> {
        public boolean get(T config) {
            return getter.apply(config);
        }

        public T with(T config, boolean value) {
            return setter.apply(config, value);
        }

        @Override
        public Object value(T config) {
            return get(config);
        }

        @Override
        public T copyFrom(T config, T source) {
            return with(config, get(source));
        }
    }

    /** Whole number between {@code min} and {@code max} (inclusive), shown as a slider. */
    record IntRange<T>(String key, String category, boolean requiresRestart, int min, int max,
                       Function<T, Integer> getter, BiFunction<T, Integer, T> setter) implements Setting<T> {
        public IntRange {
            if (min > max) {
                throw new IllegalArgumentException("min > max for setting " + key);
            }
        }

        public int get(T config) {
            return getter.apply(config);
        }

        public T with(T config, int value) {
            return setter.apply(config, Math.clamp(value, min, max));
        }

        @Override
        public Object value(T config) {
            return get(config);
        }

        @Override
        public T copyFrom(T config, T source) {
            return with(config, get(source));
        }
    }

    /**
     * One of a fixed list of values, shown as a button that cycles through them. Value labels are
     * {@code <modId>.config.<key>.<value name in lower case>}.
     */
    record Choice<T, E extends Enum<E>>(String key, String category, boolean requiresRestart, List<E> values,
                                        Function<T, E> getter, BiFunction<T, E, T> setter) implements Setting<T> {
        public Choice {
            values = List.copyOf(values);
            if (values.isEmpty()) {
                throw new IllegalArgumentException("no values for setting " + key);
            }
        }

        public E get(T config) {
            return getter.apply(config);
        }

        public T with(T config, E value) {
            return setter.apply(config, value);
        }

        @Override
        public Object value(T config) {
            return get(config);
        }

        @Override
        public T copyFrom(T config, T source) {
            return with(config, get(source));
        }
    }

    /** Free text with a maximum length (further rules come from the config codec). */
    record Text<T>(String key, String category, boolean requiresRestart, int maxLength,
                   Function<T, String> getter, BiFunction<T, String, T> setter) implements Setting<T> {
        public Text {
            if (maxLength < 1) {
                throw new IllegalArgumentException("maxLength must be >= 1 for setting " + key);
            }
        }

        public String get(T config) {
            return getter.apply(config);
        }

        public T with(T config, String value) {
            return setter.apply(config, value);
        }

        @Override
        public Object value(T config) {
            return get(config);
        }

        @Override
        public T copyFrom(T config, T source) {
            return with(config, get(source));
        }
    }

    /**
     * A button in the settings screen that runs an action (e.g. "Open HUD editor") instead of editing a value.
     * Added in True Core 0.2.0; it never changes the config, so reset and "changed" ignore it.
     */
    record Action<T>(String key, String category, boolean requiresRestart, Runnable action) implements Setting<T> {
        public void run() {
            action.run();
        }

        @Override
        public Object value(T config) {
            return key;
        }

        @Override
        public T copyFrom(T config, T source) {
            return config;
        }
    }
}

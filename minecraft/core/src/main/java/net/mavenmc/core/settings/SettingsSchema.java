package net.mavenmc.core.settings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * The settings of one config in display order, grouped by category.
 *
 * <pre>{@code
 * SettingsSchema.builder(MyConfig.class)
 *         .category("general")
 *         .toggle("enabled", MyConfig::enabled, MyConfig::withEnabled)
 *         .intRange("radius", 1, 16, MyConfig::radius, MyConfig::withRadius).restartRequired()
 *         .build();
 * }</pre>
 *
 * @param <T> type of the config object
 */
public final class SettingsSchema<T> {
    private static final Pattern KEY = Pattern.compile("[a-z0-9_.]+|[a-z][A-Za-z0-9]*");

    private final List<Setting<T>> settings;

    private SettingsSchema(List<Setting<T>> settings) {
        this.settings = List.copyOf(settings);
    }

    public static <T> Builder<T> builder(Class<T> configType) {
        return new Builder<>();
    }

    /** All settings in display order. */
    public List<Setting<T>> settings() {
        return settings;
    }

    /** Settings grouped by category, categories in order of first appearance. */
    public Map<String, List<Setting<T>>> byCategory() {
        Map<String, List<Setting<T>>> result = new LinkedHashMap<>();
        for (Setting<T> setting : settings) {
            result.computeIfAbsent(setting.category(), c -> new ArrayList<>()).add(setting);
        }
        return result;
    }

    /** Copy of {@code config} where every setting has its value from {@code defaults}. */
    public T resetAll(T config, T defaults) {
        T result = config;
        for (Setting<T> setting : settings) {
            result = setting.copyFrom(result, defaults);
        }
        return result;
    }

    /** Settings whose values differ between the two configs. */
    public List<Setting<T>> changed(T a, T b) {
        return settings.stream().filter(s -> s.differs(a, b)).toList();
    }

    public static final class Builder<T> {
        private final List<Setting<T>> settings = new ArrayList<>();
        private final Set<String> keys = new HashSet<>();
        private String category = "general";

        private Builder() {
        }

        /** Settings added after this call belong to the given category. */
        public Builder<T> category(String category) {
            this.category = checkKey(category);
            return this;
        }

        public Builder<T> toggle(String key, Function<T, Boolean> getter, BiFunction<T, Boolean, T> setter) {
            return add(new Setting.Toggle<>(checkUnique(key), category, false, getter, setter));
        }

        public Builder<T> intRange(String key, int min, int max, Function<T, Integer> getter, BiFunction<T, Integer, T> setter) {
            return add(new Setting.IntRange<>(checkUnique(key), category, false, min, max, getter, setter));
        }

        public <E extends Enum<E>> Builder<T> choice(String key, Class<E> type, Function<T, E> getter, BiFunction<T, E, T> setter) {
            return add(new Setting.Choice<>(checkUnique(key), category, false, List.of(type.getEnumConstants()), getter, setter));
        }

        public Builder<T> text(String key, int maxLength, Function<T, String> getter, BiFunction<T, String, T> setter) {
            return add(new Setting.Text<>(checkUnique(key), category, false, maxLength, getter, setter));
        }

        /** A button that runs {@code action} (client side, e.g. opens a screen); it holds no value. Since 0.2.0. */
        public Builder<T> action(String key, Runnable action) {
            return add(new Setting.Action<>(checkUnique(key), category, false, action));
        }

        /** Marks the setting added last as "takes effect after a restart". */
        public Builder<T> restartRequired() {
            if (settings.isEmpty()) {
                throw new IllegalStateException("restartRequired() must follow a setting");
            }
            int last = settings.size() - 1;
            settings.set(last, withRestart(settings.get(last)));
            return this;
        }

        public SettingsSchema<T> build() {
            if (settings.isEmpty()) {
                throw new IllegalStateException("a settings schema needs at least one setting");
            }
            return new SettingsSchema<>(settings);
        }

        private Builder<T> add(Setting<T> setting) {
            settings.add(setting);
            return this;
        }

        private String checkUnique(String key) {
            checkKey(key);
            if (!keys.add(key)) {
                throw new IllegalArgumentException("duplicate setting key " + key);
            }
            return key;
        }

        private static String checkKey(String key) {
            if (key == null || !KEY.matcher(key).matches()) {
                throw new IllegalArgumentException("invalid key '" + key + "' (use camelCase or lower_case)");
            }
            return key;
        }

        private static <T> Setting<T> withRestart(Setting<T> s) {
            return switch (s) {
                case Setting.Toggle<T> t -> new Setting.Toggle<>(t.key(), t.category(), true, t.getter(), t.setter());
                case Setting.IntRange<T> i -> new Setting.IntRange<>(i.key(), i.category(), true, i.min(), i.max(), i.getter(), i.setter());
                case Setting.Choice<T, ?> c -> restartChoice(c);
                case Setting.Text<T> x -> new Setting.Text<>(x.key(), x.category(), true, x.maxLength(), x.getter(), x.setter());
                case Setting.Action<T> a -> new Setting.Action<>(a.key(), a.category(), true, a.action());
            };
        }

        private static <T, E extends Enum<E>> Setting<T> restartChoice(Setting.Choice<T, E> c) {
            return new Setting.Choice<>(c.key(), c.category(), true, c.values(), c.getter(), c.setter());
        }
    }
}

package net.mavenmc.core.settings;

import java.util.Locale;

/**
 * Translation keys and readable fallbacks for the True settings screen (moved from True ModMenu to True Core
 * in 0.4.0 so every True mod carries its settings screen). Keys:
 * <ul>
 *   <li>{@code <modId>.config.<key>} – label, {@code <modId>.config.<key>.tooltip} – optional description</li>
 *   <li>{@code <modId>.config.<key>.<value>} – value of a choice (enum constant in lower case)</li>
 *   <li>{@code <modId>.config.category.<category>} – category heading</li>
 * </ul>
 * Missing translations fall back to a readable form of the key, e.g. {@code welcomeMessageEnabled} becomes
 * "Welcome message enabled".
 */
public final class SettingTexts {
    private SettingTexts() {
    }

    public static String labelKey(String modId, String key) {
        return modId + ".config." + key;
    }

    public static String tooltipKey(String modId, String key) {
        return labelKey(modId, key) + ".tooltip";
    }

    public static String valueKey(String modId, String key, Enum<?> value) {
        return labelKey(modId, key) + "." + value.name().toLowerCase(Locale.ROOT);
    }

    public static String categoryKey(String modId, String category) {
        return modId + ".config.category." + category;
    }

    /** "welcomeMessageEnabled", "NAME_ASCENDING" or "true_mods" to "Welcome message enabled", "Name ascending", "True mods". */
    public static String humanize(String key) {
        StringBuilder words = new StringBuilder();
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c == '_' || c == '.' || c == '-') {
                words.append(' ');
            } else if (Character.isUpperCase(c) && i > 0 && Character.isLowerCase(key.charAt(i - 1))) {
                words.append(' ').append(c);
            } else {
                words.append(c);
            }
        }
        String text = words.toString().strip().replaceAll(" +", " ").toLowerCase(Locale.ROOT);
        return text.isEmpty() ? key : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}

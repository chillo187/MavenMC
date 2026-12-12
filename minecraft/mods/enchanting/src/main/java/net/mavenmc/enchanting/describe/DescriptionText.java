package net.mavenmc.enchanting.describe;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure helpers for enchantment descriptions (no Minecraft classes, unit-tested): which translation keys hold
 * a description, and how a long description is wrapped into tooltip lines.
 */
public final class DescriptionText {
    /**
     * Key suffixes, in the order they are tried. The same suffixes as the Enchantment Descriptions mod, so
     * description packs written for it keep working.
     */
    public static final List<String> SUFFIXES = List.of(".desc", ".description", ".info");

    /** Characters per tooltip line before a description is wrapped. */
    public static final int LINE_LENGTH = 42;

    private DescriptionText() {
    }

    /** {@code enchantment.minecraft.sharpness} for the id {@code minecraft:sharpness}. */
    public static String nameKey(String namespace, String path) {
        return "enchantment." + namespace + "." + path;
    }

    /** The description keys to try for an enchantment's name key, e.g. {@code enchantment.minecraft.sharpness.desc}. */
    public static List<String> candidates(String nameKey) {
        List<String> keys = new ArrayList<>(SUFFIXES.size());
        for (String suffix : SUFFIXES) {
            keys.add(nameKey + suffix);
        }
        return keys;
    }

    /**
     * Wraps a description at word borders into lines of at most {@code maxLength} characters. A single word
     * longer than a line stays whole. Explicit line breaks ({@code \n}) are kept.
     */
    public static List<String> wrap(String text, int maxLength) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.strip().split(" +")) {
                if (word.isEmpty()) {
                    continue;
                }
                if (!line.isEmpty() && line.length() + 1 + word.length() > maxLength) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                if (!line.isEmpty()) {
                    line.append(' ');
                }
                line.append(word);
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
        }
        return lines;
    }

    /** Roman numeral for 1–10 (as vanilla level names), otherwise the plain number. */
    public static String levelText(int level) {
        String[] roman = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return level >= 1 && level <= 10 ? roman[level - 1] : String.format(Locale.ROOT, "%d", level);
    }
}

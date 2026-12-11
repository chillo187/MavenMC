package net.mavenmc.essentials.client.beam;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The colour of an item, read once from its texture (port of Loot Beams by Vitral): a weighted average of the visible
 * pixels, saturated and bright pixels counting more. Tinted items (potions, dyed leather) use their tint. Grey and
 * white items keep the tier colour; very dark ones are brightened.
 */
final class ItemColour {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_essentials");
    private static final int NONE = -1;
    private static final Map<Item, Integer> BY_ITEM = new HashMap<>();
    private static final Set<Item> TINTED = new HashSet<>();
    private static final Map<ItemStack, Integer> BY_STACK = new WeakHashMap<>();

    private ItemColour() {
    }

    /** Forgets every colour (resource reload). */
    static void clear() {
        BY_ITEM.clear();
        TINTED.clear();
        BY_STACK.clear();
    }

    /** The item's colour (RGB), or {@code fallback} for grey, white and unreadable items. */
    static int of(ItemStack stack, int fallback) {
        Item item = stack.getItem();
        Integer colour = BY_ITEM.get(item);
        if (colour == null) {
            colour = NONE;
            try {
                if (ItemLook.tint(stack) != NONE) {
                    TINTED.add(item);
                } else {
                    int[] pixels = ItemLook.pixels(stack);
                    if (pixels != null) {
                        colour = average(pixels);
                    }
                }
            } catch (Throwable e) {
                LOGGER.debug("[true_essentials] no beam colour for {}: {}", item, e.toString());
            }
            BY_ITEM.put(item, colour);
        }
        if (TINTED.contains(item)) {
            colour = BY_STACK.get(stack);
            if (colour == null) {
                colour = NONE;
                try {
                    int tint = ItemLook.tint(stack);
                    colour = tint == NONE ? NONE : readable(tint);
                } catch (Throwable e) {
                    LOGGER.debug("[true_essentials] no beam tint for {}: {}", item, e.toString());
                }
                BY_STACK.put(stack, colour);
            }
        }
        return colour == NONE ? fallback : colour;
    }

    static int average(int[] pixels) {
        double red = 0;
        double green = 0;
        double blue = 0;
        double total = 0;
        for (int pixel : pixels) {
            double alpha = (pixel >>> 24) / 255.0;
            if (alpha < 0.1) {
                continue;
            }
            int r = pixel >> 16 & 255;
            int g = pixel >> 8 & 255;
            int b = pixel & 255;
            int max = Math.max(r, Math.max(g, b));
            int min = Math.min(r, Math.min(g, b));
            double saturation = max == 0 ? 0 : (max - min) / (double) max;
            double value = max / 255.0;
            double weight = alpha * (0.04 + saturation * saturation) * (0.25 + value);
            red += r * weight;
            green += g * weight;
            blue += b * weight;
            total += weight;
        }
        if (total <= 0) {
            return NONE;
        }
        return readable((int) Math.round(red / total) << 16 | (int) Math.round(green / total) << 8 | (int) Math.round(blue / total));
    }

    /** A colour that reads as a beam: grey and white give none, dark colours are brightened. */
    static int readable(int rgb) {
        float[] hsv = hsv(rgb & 0xFFFFFF);
        float saturation = hsv[1];
        float value = hsv[2];
        if (value < 0.35F) {
            if (saturation >= 0.08F) {
                saturation = Math.max(Math.max(0, Math.min(1, saturation * 1.5F)), 0.3F);
            }
        } else if (saturation < 0.2F) {
            return NONE;
        }
        return rgbOf(hsv[0], saturation, Math.max(value, 0.8F));
    }

    private static float[] hsv(int rgb) {
        float r = (rgb >> 16 & 255) / 255.0F;
        float g = (rgb >> 8 & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float hue;
        if (delta == 0) {
            hue = 0;
        } else if (max == r) {
            hue = (g - b) / delta / 6.0F;
        } else if (max == g) {
            hue = ((b - r) / delta + 2) / 6.0F;
        } else {
            hue = ((r - g) / delta + 4) / 6.0F;
        }
        if (hue < 0) {
            hue += 1;
        }
        return new float[] {hue, max == 0 ? 0 : delta / max, max};
    }

    private static int rgbOf(float hue, float saturation, float value) {
        float h = hue * 6.0F;
        int sector = (int) Math.floor(h) % 6;
        float f = h - (float) Math.floor(h);
        float p = value * (1 - saturation);
        float q = value * (1 - f * saturation);
        float t = value * (1 - (1 - f) * saturation);
        float r;
        float g;
        float b;
        switch (sector) {
            case 0 -> { r = value; g = t; b = p; }
            case 1 -> { r = q; g = value; b = p; }
            case 2 -> { r = p; g = value; b = t; }
            case 3 -> { r = p; g = q; b = value; }
            case 4 -> { r = t; g = p; b = value; }
            default -> { r = value; g = p; b = q; }
        }
        return Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }
}

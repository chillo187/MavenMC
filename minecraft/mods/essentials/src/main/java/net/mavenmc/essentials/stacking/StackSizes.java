package net.mavenmc.essentials.stacking;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Stack sizes of potions and stews in use on this side (package E6). The server takes them from its config and tells
 * every client with True Essentials; a client on a server without the mod keeps vanilla's 1, so both sides always agree.
 */
public final class StackSizes {
    /** Vanilla: no stacking, no cooldown. */
    public static final Values VANILLA = new Values(1, 1, 0);

    /** @param potions most potions per slot, {@code stews} most stews, {@code throwCooldown} ticks after a throw */
    public record Values(int potions, int stews, int throwCooldown) {
    }

    private static volatile Values current = VANILLA;

    private StackSizes() {
    }

    public static Values current() {
        return current;
    }

    public static void set(Values values) {
        current = values;
    }

    /** The stack size this mod gives the item, or 0 if it leaves the item alone. */
    public static int of(Item item) {
        if (item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION) {
            return current.potions();
        }
        if (item == Items.MUSHROOM_STEW || item == Items.RABBIT_STEW || item == Items.BEETROOT_SOUP || item == Items.SUSPICIOUS_STEW) {
            return current.stews();
        }
        return 0;
    }

    /** Whether the item is a potion that may stack here (for the brewing stand, which must still take one). */
    public static boolean isPotion(Item item) {
        return item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION;
    }
}

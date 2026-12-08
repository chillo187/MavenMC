package net.mavenmc.hud.client.modules;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.mavenmc.hud.api.AmmoSource;
import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Counts the arrows for the quiver of the Armor HUD: inventory, off hand and the ammo sources of other mods
 * (API {@link AmmoSource}, e.g. arrows in a worn backpack). Called once per tick, creates no objects.
 */
public final class AmmoCounter {
    private record Source(String provider, AmmoSource source) {
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();
    private static int total;
    private static final Consumer<ItemStack> COUNTER = stack -> {
        if (stack != null && !stack.isEmpty()
                && (stack.getItem() == Items.ARROW || stack.getItem() == Items.SPECTRAL_ARROW || stack.getItem() == Items.TIPPED_ARROW)) {
            total += stack.getCount();
        }
    };

    private AmmoCounter() {
    }

    /** Adds an ammo source of another mod (called by the plugin loader). */
    public static void addSource(String provider, AmmoSource source) {
        SOURCES.add(new Source(provider, source));
    }

    /** All arrows a bow can use right now. */
    public static int countArrows(Minecraft minecraft) {
        total = 0;
        NonNullList<ItemStack> items = minecraft.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
            COUNTER.accept(items.get(i));
        }
        COUNTER.accept(minecraft.player.getOffhandItem());
        for (Source source : SOURCES) {
            try {
                source.source().collect(minecraft, COUNTER);
            } catch (RuntimeException e) {
                SOURCES.remove(source);
                TrueHudClient.LOGGER.error("[{}] Ammo source of mod '{}' failed and was switched off.",
                        HudConfig.MOD_ID, source.provider(), e);
            }
        }
        return total;
    }
}

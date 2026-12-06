package net.mavenmc.hud.api;

import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Extra item stacks for the Ammo HUD, e.g. arrows in a worn backpack that bows can shoot from. Registered with
 * {@link HudModuleRegistrar#registerAmmoSource}. True HUD calls {@link #collect} once per client tick while the
 * player is in a world; pass every stack that may hold ammo to {@code sink} (True HUD picks the arrows and
 * rockets itself). Do not keep or change the stacks; do not create objects you do not need – this runs 20 times
 * per second. A source that throws is logged and switched off for the session.
 *
 * @since True HUD 0.2.0
 */
@FunctionalInterface
public interface AmmoSource {
    void collect(Minecraft minecraft, Consumer<ItemStack> sink);
}

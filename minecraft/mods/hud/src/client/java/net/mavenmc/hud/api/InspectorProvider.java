package net.mavenmc.hud.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Adds own lines to the True HUD Inspector for the block or entity the player looks at (like a Jade component
 * provider). Register it in {@link TrueHudPlugin#registerModules} with
 * {@link HudModuleRegistrar#registerInspectorProvider}.
 *
 * <p>Called on the client thread when the target changes and then once per second – not every frame, so a
 * provider may do small lookups. Only client-side data is available (what the client world knows). A provider that
 * throws is switched off with a log message; it never crashes the game.
 *
 * @since True HUD 0.2.0
 */
public interface InspectorProvider {
    /** Lines for a block; add nothing if the block is not yours. */
    default void appendBlock(Level level, BlockPos pos, BlockState state, InspectorLines lines) {
    }

    /** Lines for an entity; add nothing if the entity is not yours. */
    default void appendEntity(Entity entity, InspectorLines lines) {
    }
}

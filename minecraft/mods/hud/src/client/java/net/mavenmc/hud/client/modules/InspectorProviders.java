package net.mavenmc.hud.client.modules;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.mavenmc.hud.api.InspectorLines;
import net.mavenmc.hud.api.InspectorProvider;
import net.mavenmc.hud.client.TrueHudClient;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Inspector providers of other mods (API). A provider that throws is switched off, like a failing ammo source. */
public final class InspectorProviders {
    private record Registered(String mod, InspectorProvider provider) {
    }

    private static final List<Registered> PROVIDERS = new CopyOnWriteArrayList<>();

    private InspectorProviders() {
    }

    public static void add(String mod, InspectorProvider provider) {
        PROVIDERS.add(new Registered(mod, provider));
    }

    static void appendBlock(Level level, BlockPos pos, BlockState state, InspectorLines lines) {
        for (Registered registered : PROVIDERS) {
            try {
                registered.provider().appendBlock(level, pos, state, lines);
            } catch (RuntimeException e) {
                switchOff(registered, e);
            }
        }
    }

    static void appendEntity(Entity entity, InspectorLines lines) {
        for (Registered registered : PROVIDERS) {
            try {
                registered.provider().appendEntity(entity, lines);
            } catch (RuntimeException e) {
                switchOff(registered, e);
            }
        }
    }

    private static void switchOff(Registered registered, RuntimeException e) {
        PROVIDERS.remove(registered);
        TrueHudClient.LOGGER.error("[{}] Inspector provider of mod '{}' failed and was switched off.",
                TrueHudClient.MOD_ID, registered.mod(), e);
    }
}

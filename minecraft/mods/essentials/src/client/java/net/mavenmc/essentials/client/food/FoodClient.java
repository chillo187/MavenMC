package net.mavenmc.essentials.client.food;

import java.text.DecimalFormat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.gameplay.FoodSyncPayloads;
import net.mavenmc.essentials.mixin.FoodDataAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * Client side of the food values (package G1, port of AppleSkin): receives saturation, exhaustion and the natural
 * regeneration rule, ticks the flashing of the HUD overlays, and adds the food line to the debug screen (F3).
 */
public final class FoodClient {
    private static boolean naturalRegeneration = true;

    private FoodClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FoodSyncPayloads.Exhaustion.TYPE, (payload, context) -> context.client().execute(() -> {
            if (context.client().player != null) {
                ((FoodDataAccessor) context.client().player.getFoodData()).trueEssentials$setExhaustion(payload.exhaustion());
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(FoodSyncPayloads.Saturation.TYPE, (payload, context) -> context.client().execute(() -> {
            if (context.client().player != null) {
                context.client().player.getFoodData().setSaturation(payload.saturation());
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(FoodSyncPayloads.NaturalRegeneration.TYPE,
                (payload, context) -> naturalRegeneration = payload.enabled());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> naturalRegeneration = true);
        ClientTickEvents.START_CLIENT_TICK.register(client -> FoodHud.clientTick());
        DebugScreenEntries.register(DebugEntry.ID, new DebugEntry());
    }

    static boolean naturalRegeneration() {
        return naturalRegeneration;
    }

    static float exhaustion(Player player) {
        return ((FoodDataAccessor) player.getFoodData()).trueEssentials$exhaustion();
    }

    /** "hunger: 20, sat: 5, exh: 1.20/4" in the debug screen, as AppleSkin. */
    private static final class DebugEntry implements DebugScreenEntry {
        static final Identifier ID = TrueEssentials.id("food_stats");
        private static final Identifier SECTION = TrueEssentials.id("debug_info");
        private static final DecimalFormat SATURATION = new DecimalFormat("#.##");
        private static final DecimalFormat EXHAUSTION = new DecimalFormat("0.00");
        private static final DecimalFormat EXHAUSTION_MAX = new DecimalFormat("#.##");

        @Override
        public void display(DebugScreenDisplayer lines, @Nullable Level level, @Nullable LevelChunk clientChunk, @Nullable LevelChunk chunk) {
            Minecraft minecraft = Minecraft.getInstance();
            if (level == null || minecraft.player == null || !TrueEssentialsClient.CONFIG.get().gameplay().foodDebug()) {
                return;
            }
            FoodData stats = minecraft.player.getFoodData();
            lines.addToGroup(SECTION, "hunger: " + stats.getFoodLevel() + ", sat: " + SATURATION.format(stats.getSaturationLevel()) + ", exh: "
                    + EXHAUSTION.format(exhaustion(minecraft.player)) + "/" + EXHAUSTION_MAX.format(FoodValues.MAX_EXHAUSTION));
        }
    }
}

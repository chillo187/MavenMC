package net.mavenmc.weapons.client.dummy;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.weapons.dummy.DummyHitPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * Damage numbers and DPS above training dummies. Each hit shows its damage rising for one second; the DPS is the
 * damage of the current fight divided by its length (at least one second). A fight ends three seconds after the last
 * hit; its DPS stays visible for two more seconds.
 */
public final class DummyDamageNumbers {
    private static final long NUMBER_MILLIS = 1000;
    private static final long FIGHT_PAUSE_MILLIS = 3000;
    private static final long SHOW_MILLIS = 5000;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Map<Integer, Fight> FIGHTS = new HashMap<>();

    private DummyDamageNumbers() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(DummyHitPayload.TYPE,
                (payload, context) -> hit(payload.entityId(), payload.amount()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FIGHTS.clear());
    }

    private static void hit(int entityId, float amount) {
        long now = System.currentTimeMillis();
        Fight fight = FIGHTS.computeIfAbsent(entityId, id -> new Fight());
        if (fight.total == 0.0F || now - fight.last > FIGHT_PAUSE_MILLIS) {
            fight.start = now;
            fight.total = 0.0F;
        }
        fight.total += amount;
        fight.last = now;
        // Spread the numbers a little, so quick hits don't cover each other.
        float dx = (fight.hits.size() % 3 - 1) * 0.25F;
        fight.hits.addLast(new Hit(amount, now, dx));
    }

    static void submit(TrainingDummyRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState camera) {
        Fight fight = FIGHTS.get(state.entityId);
        if (fight == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - fight.last > SHOW_MILLIS) {
            FIGHTS.remove(state.entityId);
            return;
        }
        while (!fight.hits.isEmpty() && now - fight.hits.peekFirst().time > NUMBER_MILLIS) {
            fight.hits.removeFirst();
        }
        Vec3 above = new Vec3(0.0, state.boundingBoxHeight + 0.35, 0.0);
        float seconds = Math.max(1.0F, (fight.last - fight.start) / 1000.0F);
        collector.submitNameTag(poseStack, above, 0, Component.translatable("entity.true_weapons.training_dummy.dps",
                format(fight.total / seconds)).withStyle(ChatFormatting.GOLD), true, FULL_BRIGHT, camera);
        for (Hit hit : fight.hits) {
            float progress = (now - hit.time) / (float) NUMBER_MILLIS;
            poseStack.pushPose();
            poseStack.translate(hit.dx, 0.0F, 0.0F);
            collector.submitNameTag(poseStack, above, -12 - Math.round(progress * 24.0F),
                    Component.literal(format(hit.amount)).withStyle(ChatFormatting.RED), true, FULL_BRIGHT, camera);
            poseStack.popPose();
        }
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private record Hit(float amount, long time, float dx) {
    }

    private static final class Fight {
        final ArrayDeque<Hit> hits = new ArrayDeque<>();
        long start;
        long last;
        float total;
    }
}

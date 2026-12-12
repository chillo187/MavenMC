package net.mavenmc.essentials.client.beam;

import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamSettings;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Loot beams per dropped item and frame (package G3): colour, scrolling time, fading near the player (as LootBeams
 * 3.6.1), shorter beams of ordinary items, beams only on the ground, and the name of the item you look at.
 */
public final class LootBeams {
    /** The beam fades from this distance (blocks) down to {@link #NEAR}. */
    private static final float FADE_START = 3.0F;
    private static final float NEAR = 1.0F;
    private static final float MIN_FADE = 0.2F;
    /** Height of the white beam of ordinary items (as LootBeams 3.6.1). */
    private static final float COMMON_LENGTH = 0.65F;
    /** Names of looked-at items up to this distance. */
    private static final double NAME_RANGE = 16.0;
    /** How far (blocks) the view ray may pass beside an item that still counts as looked at. */
    private static final double NAME_AIM = 0.35;

    private LootBeams() {
    }

    public static void extract(ItemEntity entity, ItemEntityRenderState state, float partialTick) {
        BeamState beam = (BeamState) state;
        BeamSettings settings = TrueEssentialsClient.CONFIG.get().beams();
        ItemStack stack = entity.getItem();
        beam.trueEssentials$setMotes(Motes.own(entity), partialTick);
        if (settings.groundOnly() && !entity.onGround() && !entity.isInWater()) {
            beam.trueEssentials$setBeam(0, 0, 0, 0);
            return;
        }
        Beams.Look look = Beams.look(stack, state.distanceToCameraSq);
        if (look.color() == 0) {
            beam.trueEssentials$setBeam(0, 0, 0, 0);
            return;
        }
        float distance = (float) Math.sqrt(state.distanceToCameraSq);
        float fade = settings.fadeNear() ? Mth.clamp((distance - NEAR) / (FADE_START - NEAR), MIN_FADE, 1.0F) : 1.0F;
        float length = settings.shorterCommon() && look.tier() == 0 ? COMMON_LENGTH : 1.0F;
        float time = Math.floorMod(entity.level().getGameTime(), 2400) + partialTick;
        beam.trueEssentials$setBeam(look.color(), time, fade, length);
        if (settings.nameOnLook() && state.nameTag == null && lookedAt(entity, partialTick)) {
            Component name = stack.getHoverName().copy().withStyle(stack.getRarity().color());
            state.nameTag = stack.getCount() > 1 ? Component.empty().append(name).append(" x" + stack.getCount()) : name;
            state.nameTagAttachment = new Vec3(0, entity.getBbHeight() + 0.35, 0);
        }
    }

    /** Whether the view ray passes the item closely. */
    private static boolean lookedAt(ItemEntity entity, float partialTick) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        Vec3 eye = camera.position();
        Vec3 centre = entity.getPosition(partialTick).add(0, entity.getBbHeight() / 2.0, 0);
        Vec3 toItem = centre.subtract(eye);
        double along = toItem.dot(Vec3.directionFromRotation(camera.xRot(), camera.yRot()));
        if (along <= 0 || along > NAME_RANGE) {
            return false;
        }
        double beside = Math.sqrt(Math.max(0, toItem.lengthSqr() - along * along));
        return beside <= NAME_AIM + along * 0.01;
    }
}

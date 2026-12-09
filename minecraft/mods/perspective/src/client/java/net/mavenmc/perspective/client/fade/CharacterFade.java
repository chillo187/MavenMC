package net.mavenmc.perspective.client.fade;

import net.mavenmc.perspective.client.TruePerspectiveClient;
import net.mavenmc.perspective.config.PerspectiveConfig;
import net.mavenmc.perspective.view.AimMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** How transparent the own character is, depending on the camera distance (third person, only on this screen). */
public final class CharacterFade {
    private static @Nullable EntityRenderState character;
    private static float alpha = 1.0F;

    private CharacterFade() {
    }

    /** Called for every entity of the world that is about to be drawn. */
    public static void extracted(Entity entity, EntityRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (entity != minecraft.player) {
            return;
        }
        PerspectiveConfig config = TruePerspectiveClient.config();
        character = state;
        if (!config.fade() || minecraft.options.getCameraType().isFirstPerson()) {
            alpha = 1.0F;
            return;
        }
        double distance = Math.sqrt(entity.getBoundingBox().distanceToSqr(minecraft.gameRenderer.mainCamera().position()));
        alpha = AimMath.characterAlpha(distance, config.fadeDistance() / 100.0, 1.0F - config.fadeStrength() / 100.0F);
    }

    /** A fading collector for the own character when the camera is near, otherwise {@code collector} itself. */
    public static SubmitNodeCollector wrap(SubmitNodeCollector collector, EntityRenderState state) {
        return state == character && alpha < 0.999F ? new FadingCollector(collector, alpha) : collector;
    }

    /** Opacity of the own character in the last frame (client game test). */
    public static float alpha() {
        return alpha;
    }
}

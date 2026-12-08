package net.mavenmc.combat.client;

import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import java.util.function.Supplier;
import org.jetbrains.annotations.NotNull;

/**
 * Blends this layer over the layers below by a weight that changes every frame – the aim poses: the "aim up" and
 * "aim down" layers lie over "aim straight" with the weight |pitch| / 90 (the reference's aim animation does the same
 * between its forward and up/down poses). Rotations turn the short way (see {@link SlerpFade}).
 */
public final class PitchBlend extends AbstractModifier {
    private final Supplier<Float> weight;

    /** @param weight 0 (only the layers below) to 1 (only this layer), read for every bone of every frame */
    public PitchBlend(Supplier<Float> weight) {
        this.weight = weight;
    }

    @Override
    @SuppressWarnings("deprecation") // PlayerAnimBone.bend: the only way to blend Bendable Cuboids' bends
    public void get3DTransform(@NotNull PlayerAnimBone bone) {
        if (anim == null) {
            return;
        }
        float a = Math.clamp(weight.get(), 0.0F, 1.0F);
        if (a <= 0.0F) {
            return;
        }
        PlayerAnimBone target = new PlayerAnimBone(bone.getName());
        target.copyOtherBone(bone);
        anim.get3DTransform(target);
        if (a >= 1.0F) {
            bone.copyOtherBone(target);
            return;
        }
        SlerpFade.slerpRotation(bone.rotation, target.rotation, a, SlerpFade.isItem(bone.getName()));
        bone.position.lerp(target.position, a);
        bone.scale.lerp(target.scale, a);
        bone.bend += (target.bend - bone.bend) * a;
    }
}

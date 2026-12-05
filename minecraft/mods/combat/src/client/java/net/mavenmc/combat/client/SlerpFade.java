package net.mavenmc.combat.client;

import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.enums.FadeType;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Fade between two poses that turns every limb the short way. PAL's own fade adds the Euler angles linearly, so a
 * blend between, say, -170 and +170 degrees spins the limb almost once around – the "arm spins when pressing W" and
 * "weapon turns in all directions on the way back" effects. This fade converts both poses to quaternions and
 * slerps them (like Epic Fight's own pose blending); positions, scale and bend stay linear.
 */
public final class SlerpFade extends AbstractFadeModifier {
    private final FadeType type;
    /** Fade-out at a fixed time after creation instead of at the end of the animation. */
    private final boolean fixedEnd;

    private SlerpFade(int length, FadeType type, boolean fixedEnd) {
        super(length);
        this.type = type;
        this.fixedEnd = fixedEnd;
    }

    /** Fades into the new animation (from the previous animation of the layer, or from the layers below). */
    public static SlerpFade in(int ticks) {
        return new SlerpFade(Math.max(1, ticks), FadeType.FADE_IN, false);
    }

    /** Fades out over the last ticks of the current animation, back to the layers below. */
    public static SlerpFade atEnd(int ticks) {
        return new SlerpFade(Math.max(1, ticks), FadeType.FADE_OUT, false);
    }

    /** Fades out from now on, over the given ticks. */
    public static SlerpFade now(int ticks) {
        return new SlerpFade(Math.max(1, ticks), FadeType.FADE_OUT, true);
    }

    @Override
    protected float getAlpha(String boneName, float progress) {
        float p = Math.clamp(progress, 0.0F, 1.0F);
        return (float) (1.0 - Math.cos(Math.PI * p)) / 2.0F; // ease in-out sine
    }

    @Override
    protected FadeType getFadeType() {
        return type;
    }

    @Override
    protected float getEndTime(String boneName) {
        return fixedEnd ? length : super.getEndTime(boneName);
    }

    @Override
    @SuppressWarnings("deprecation") // PlayerAnimBone.bend: the only way to blend Bendable Cuboids' bends
    public void get3DTransform(@NotNull PlayerAnimBone bone) {
        float progress = calculateProgress(tickDelta, bone.getName());
        if (progress > 1) {
            if (anim != null) {
                anim.get3DTransform(bone);
            }
            return;
        }
        PlayerAnimBone target = new PlayerAnimBone(bone.getName());
        target.copyOtherBone(bone);
        if (anim != null) {
            anim.get3DTransform(target);
        }
        if (type == FadeType.FADE_IN && transitionAnimation != null && transitionAnimation.isActive()) {
            transitionAnimation.get3DTransform(bone);
        }
        float a = getAlpha(bone.getName(), progress);
        Quaternionf from = new Quaternionf().rotationZYX(bone.rotation.z, bone.rotation.y, bone.rotation.x);
        Quaternionf to = new Quaternionf().rotationZYX(target.rotation.z, target.rotation.y, target.rotation.x);
        Vector3f euler = from.slerp(to, a).getEulerAnglesZYX(new Vector3f());
        bone.rotation.set(euler);
        bone.position.lerp(target.position, a);
        bone.scale.lerp(target.scale, a);
        bone.bend += (target.bend - bone.bend) * a;
    }
}

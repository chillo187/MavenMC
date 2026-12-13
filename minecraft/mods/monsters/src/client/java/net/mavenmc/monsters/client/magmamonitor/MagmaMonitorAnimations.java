package net.mavenmc.monsters.client.magmamonitor;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

/**
 * Keyframe animations of the Magma Monitor (vanilla animation system, like the warden's and the camel's), after the
 * concept sheet's poses: idle, walk, bite (attack) and fire breath (special attack). Rotations in degrees and positions
 * in pixels are added to the model's rest pose; model space has y pointing down and the head at -z, so a positive x
 * rotation tilts the head down and swings a leg's foot backwards.
 */
public final class MagmaMonitorAnimations {
    private static final AnimationChannel.Interpolation SMOOTH = AnimationChannel.Interpolations.CATMULLROM;
    private static final AnimationChannel.Interpolation LINEAR = AnimationChannel.Interpolations.LINEAR;

    /**
     * Lizard gait (owner feedback 2026-12-13): the sprawled legs swing forward and back around the shoulder and lift
     * the knee while they swing forward; diagonal pairs move together, the body sways, the head stays steady and the
     * tail waves behind.
     */
    public static final AnimationDefinition WALK = AnimationDefinition.Builder.withLength(1.0F).looping()
            .addAnimation("right_front_leg", stride(-1, 0.0F))
            .addAnimation("left_hind_leg", stride(1, 0.0F))
            .addAnimation("left_front_leg", stride(1, 0.5F))
            .addAnimation("right_hind_leg", stride(-1, 0.5F))
            .addAnimation("body", wave(1.0F, 0, 5, 0, 0.0F))
            .addAnimation("head", wave(1.0F, 0, -5, 0, 0.0F))
            .addAnimation("tail", wave(1.0F, 0, -8, 0, 0.1F))
            .addAnimation("tail_mid", wave(1.0F, 0, -10, 0, 0.2F))
            .addAnimation("tail_tip", wave(1.0F, 0, -12, 0, 0.3F))
            .build();

    /** Calm breathing: the body rises and sinks, the head nods a little, the tail sways slowly. */
    public static final AnimationDefinition IDLE = AnimationDefinition.Builder.withLength(4.0F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                    pos(0.0F, 0, 0, 0), pos(2.0F, 0, 0.3F, 0), pos(4.0F, 0, 0, 0)))
            .addAnimation("head", wave(4.0F, 2, 0, 0, 0.1F))
            .addAnimation("tail", wave(4.0F, 0, 5, 0, 0.0F))
            .addAnimation("tail_mid", wave(4.0F, 0, 7, 0, 0.1F))
            .addAnimation("tail_tip", wave(4.0F, 0, 9, 0, 0.2F))
            .build();

    /** Bite: head rears up with the jaw open, then lunges forward and snaps shut. */
    public static final AnimationDefinition BITE = AnimationDefinition.Builder.withLength(0.75F)
            .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.15F, -16, 0, 0), rot(0.25F, -16, 0, 0),
                    rot(0.4F, 12, 0, 0), rot(0.6F, 4, 0, 0), rot(0.75F, 0, 0, 0)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                    pos(0.0F, 0, 0, 0), pos(0.15F, 0, 0, 0.5F), pos(0.4F, 0, 0, -1.5F), pos(0.75F, 0, 0, 0)))
            .addAnimation("jaw", rotation(rot(0.0F, 0, 0, 0), rot(0.15F, 30, 0, 0), rot(0.3F, 32, 0, 0),
                    rot(0.4F, 0, 0, 0), rot(0.75F, 0, 0, 0)))
            .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.15F, -3, 0, 0), rot(0.4F, 3, 0, 0),
                    rot(0.75F, 0, 0, 0)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                    pos(0.0F, 0, 0, 0), pos(0.15F, 0, 0, 1.0F), pos(0.4F, 0, 0, -1.5F), pos(0.75F, 0, 0, 0)))
            .addAnimation("right_front_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, -12, 0, 0), rot(0.75F, 0, 0, 0)))
            .addAnimation("left_front_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, -12, 0, 0), rot(0.75F, 0, 0, 0)))
            .addAnimation("tail", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, 0, 10, 0), rot(0.75F, 0, 0, 0)))
            .build();

    /**
     * Fire breath (3 s, matches MagmaMonitor.BREATH_TICKS): 0.5 s wind-up with the head raised and the mouth opening,
     * then 2.25 s of fire with the mouth wide open, the body braced low and the head sweeping a little, then back.
     */
    public static final AnimationDefinition FIRE_BREATH = AnimationDefinition.Builder.withLength(3.0F)
            .addAnimation("head", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, -22, 0, 0), rot(0.55F, 6, -6, 0),
                    rot(1.5F, 6, 6, 0), rot(2.5F, 6, -4, 0), rot(2.75F, 3, 0, 0), rot(3.0F, 0, 0, 0)))
            .addAnimation("jaw", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, 22, 0, 0), rot(0.55F, 35, 0, 0),
                    rot(2.6F, 35, 0, 0), rot(2.85F, 5, 0, 0), rot(3.0F, 0, 0, 0)))
            .addAnimation("body", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, -4, 0, 0), rot(0.55F, 2, 0, 0),
                    rot(2.6F, 2, 0, 0), rot(3.0F, 0, 0, 0)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                    pos(0.0F, 0, 0, 0), pos(0.4F, 0, 0, 1.0F), pos(0.55F, 0, -1.0F, -0.5F), pos(2.6F, 0, -1.0F, -0.5F),
                    pos(3.0F, 0, 0, 0)))
            .addAnimation("tail", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, 12, 0, 0), rot(2.6F, 12, 0, 0),
                    rot(3.0F, 0, 0, 0)))
            .addAnimation("tail_mid", rotation(rot(0.0F, 0, 0, 0), rot(0.4F, 6, 0, 0), rot(2.6F, 6, 0, 0),
                    rot(3.0F, 0, 0, 0)))
            .addAnimation("right_front_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.55F, -6, 0, 0), rot(2.6F, -6, 0, 0),
                    rot(3.0F, 0, 0, 0)))
            .addAnimation("left_front_leg", rotation(rot(0.0F, 0, 0, 0), rot(0.55F, -6, 0, 0), rot(2.6F, -6, 0, 0),
                    rot(3.0F, 0, 0, 0)))
            .build();

    private MagmaMonitorAnimations() {
    }

    private static Keyframe rot(float time, float x, float y, float z) {
        return new Keyframe(time, KeyframeAnimations.degreeVec(x, y, z), SMOOTH);
    }

    /** Position keyframe in pixels, y up (vanilla posVec flips y into model space). */
    private static Keyframe pos(float time, float x, float y, float z) {
        return new Keyframe(time, KeyframeAnimations.posVec(x, y, z), LINEAR);
    }

    private static AnimationChannel rotation(Keyframe... keyframes) {
        return new AnimationChannel(AnimationChannel.Targets.ROTATION, keyframes);
    }

    private static final float STRIDE_SWING = 22.0F;
    private static final float STRIDE_LIFT = 14.0F;

    /**
     * One leg's step over a 1 s loop: swing around the vertical axis (the foot moves along the body) and, only while
     * the foot travels forward, a lift of the knee. side: -1 right leg (model -x), +1 left leg; for both the foot is
     * furthest back at a quarter of the loop.
     */
    private static AnimationChannel stride(int side, float phase) {
        Keyframe[] keyframes = new Keyframe[17];
        for (int i = 0; i <= 16; i++) {
            double t = i / 16.0 - phase;
            float swing = (float) (-side * STRIDE_SWING * Math.sin(2.0 * Math.PI * t));
            float lift = (float) (STRIDE_LIFT * Math.max(0.0, Math.sin(2.0 * Math.PI * (t - 0.25))));
            keyframes[i] = rot(i / 16.0F, 0, swing, -side * lift);
        }
        return rotation(keyframes);
    }

    /** Looping sine rotation (degrees per axis) with a phase shift as a fraction of the loop. */
    private static AnimationChannel wave(float length, float x, float y, float z, float phase) {
        Keyframe[] keyframes = new Keyframe[9];
        for (int i = 0; i <= 8; i++) {
            float s = (float) Math.sin(2.0 * Math.PI * (i / 8.0 - phase));
            keyframes[i] = rot(length * i / 8.0F, x * s, y * s, z * s);
        }
        return rotation(keyframes);
    }
}

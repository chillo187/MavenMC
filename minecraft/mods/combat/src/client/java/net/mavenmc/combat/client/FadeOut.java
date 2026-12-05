package net.mavenmc.combat.client;

import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.enums.FadeType;

/** Fades any animation out over a fixed time (PAL's own fade-out only works towards the animation's end). */
final class FadeOut extends AbstractFadeModifier {
    FadeOut(int length) {
        super(length);
    }

    @Override
    protected float getAlpha(String boneName, float progress) {
        return (float) (1.0 - Math.cos(Math.PI * progress)) / 2.0F; // ease in-out sine
    }

    @Override
    protected FadeType getFadeType() {
        return FadeType.FADE_OUT;
    }

    @Override
    protected float getEndTime(String boneName) {
        return length;
    }
}

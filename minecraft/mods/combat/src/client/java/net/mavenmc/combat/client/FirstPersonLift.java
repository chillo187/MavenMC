package net.mavenmc.combat.client;

import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

/**
 * Raises the arms of the own player's attacks in first person (owner request 2026-12-05): Epic Fight's swings are
 * made for the third person view and pass below the first person camera, so a slash looked like no attack at all.
 * Third person and other players are unchanged.
 */
final class FirstPersonLift extends AbstractModifier {
    /** Lift of both arms in radians (about 20°). */
    static final float LIFT = (float) Math.toRadians(20.0);
    private final Entity owner;

    FirstPersonLift(Entity owner) {
        this.owner = owner;
    }

    @Override
    public void get3DTransform(@NotNull PlayerAnimBone bone) {
        super.get3DTransform(bone);
        String name = bone.getName();
        if ((name.equals("right_arm") || name.equals("left_arm")) && active()) {
            bone.rotation.x -= LIFT;
        }
    }

    private boolean active() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == owner && minecraft.options.getCameraType().isFirstPerson();
    }
}

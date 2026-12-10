package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.perspective.client.Flight;
import net.mavenmc.perspective.client.fade.CharacterFade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Notes the own character of the world, so that the same character in the inventory screen stays solid
 * and upright; the flying character gets his roll here. Mixin
 * justification: Fabric API has no event that tells world entities from entities drawn in screens.
 */
@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
    @ModifyReturnValue(method = "extractEntity", at = @At("RETURN"))
    private EntityRenderState truePerspective$noteCharacter(EntityRenderState state, Entity entity, float partialTick) {
        CharacterFade.extracted(entity, state);
        if (entity == Minecraft.getInstance().player) {
            Flight.pose(state);
        }
        return state;
    }
}

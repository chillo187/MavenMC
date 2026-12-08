package net.mavenmc.accessories.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin justification (Digging Claws, owner decision 2026-12-08: "mine like a stone pickaxe"): while worn, pickaxe
 * blocks up to the stone tier (iron ore, copper ore, lapis ...) drop their items even with the hand or a weaker tool.
 * Vanilla decides drops and the faster mining of correct tools only here; no Fabric API hook. Tier check with the
 * vanilla tag {@code incorrect_for_stone_tool}, like a stone pickaxe (idea from Artifacts' ToolTierUpgrade, MIT).
 * Runs on client and server (the client predicts the mining speed with it).
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Unique
    private static final TagKey<Block> PICKAXE = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("mineable/pickaxe"));
    @Unique
    private static final TagKey<Block> INCORRECT_FOR_STONE = TagKey.create(Registries.BLOCK,
            Identifier.withDefaultNamespace("incorrect_for_stone_tool"));

    @ModifyReturnValue(method = "hasCorrectToolForDrops", at = @At("RETURN"))
    private boolean trueAccessories$diggingClaws(boolean original, BlockState state) {
        if (original || !state.is(PICKAXE) || state.is(INCORRECT_FOR_STONE)) {
            return original;
        }
        return AccessoryAbilities.has((Player) (Object) this, Ability.DIGGING);
    }
}

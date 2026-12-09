package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.DesignChallenges;
import net.minecraft.advancements.triggers.TradeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: the Wandering Bag design unlocks with a trade with a wandering trader (Backpacked challenge, owner
 * decision 2026-12-09). The vanilla trade statistic does not tell traders apart and Fabric API has no trade event; this
 * advancement trigger fires once per completed trade with the merchant. Observes only, changes nothing.
 */
@Mixin(TradeTrigger.class)
public abstract class TradeTriggerMixin {
    @Inject(method = "trigger", at = @At("HEAD"))
    private void trueBackpacks$countWanderingTrade(ServerPlayer player, AbstractVillager merchant, ItemStack result,
                                                   CallbackInfo ci) {
        if (merchant instanceof WanderingTrader) {
            DesignChallenges.add(player, DesignChallenges.WANDERING, 1);
        }
    }
}

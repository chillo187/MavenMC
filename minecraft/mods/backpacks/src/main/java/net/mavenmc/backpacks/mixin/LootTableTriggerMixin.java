package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.DesignChallenges;
import net.minecraft.advancements.triggers.LootTableTrigger;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: the Mini Chest design unlocks when the player opens an unopened buried treasure chest (Backpacked
 * challenge, owner decision 2026-12-09). Vanilla reports that moment only through this advancement trigger (fired when a
 * player unpacks a chest's loot table); Fabric API has no event for it. Observes only, changes nothing.
 */
@Mixin(LootTableTrigger.class)
public abstract class LootTableTriggerMixin {
    @Inject(method = "trigger", at = @At("HEAD"))
    private void trueBackpacks$countBuriedTreasure(ServerPlayer player, ResourceKey<LootTable> lootTable, CallbackInfo ci) {
        if (BuiltInLootTables.BURIED_TREASURE.equals(lootTable)) {
            DesignChallenges.add(player, DesignChallenges.TREASURE, 1);
        }
    }
}

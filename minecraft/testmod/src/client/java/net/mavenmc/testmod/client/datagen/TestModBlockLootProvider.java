package net.mavenmc.testmod.client.datagen;

import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.minecraft.core.HolderLookup;
import net.mavenmc.testmod.registry.ModBlocks;

/** Generates block loot tables. */
public final class TestModBlockLootProvider extends FabricBlockLootSubProvider {
    public TestModBlockLootProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public void generate() {
        dropSelf(ModBlocks.TEST_BLOCK);
    }
}

package net.mavenmc.testmod.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/**
 * Data generation entrypoint ({@code runDatagen}). Output goes to {@code src/main/generated}.
 */
public final class TestModDataGenerator implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator generator) {
        FabricDataGenerator.Pack pack = generator.createPack();
        pack.addProvider(TestModModelProvider::new);
        pack.addProvider(TestModEnglishLangProvider::new);
        pack.addProvider(TestModBlockLootProvider::new);
    }
}

package net.mavenmc.testmod.client.datagen;

import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

/** Generates {@code assets/true_testmod/lang/en_us.json}. */
public final class TestModEnglishLangProvider extends FabricLanguageProvider {
    public TestModEnglishLangProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, "en_us", registries);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
        builder.add("item.true_testmod.test_item", "MavenMC Test Item");
        builder.add("block.true_testmod.test_block", "MavenMC Test Block");
        // True settings screen (net.mavenmc.testmod.config.TestModConfig.SETTINGS)
        builder.add("true_testmod.config.category.welcome", "Welcome message");
        builder.add("true_testmod.config.category.network", "Network");
        builder.add("true_testmod.config.welcomeMessageEnabled", "Send welcome message");
        builder.add("true_testmod.config.welcomeMessage", "Message");
        builder.add("true_testmod.config.welcomeMessage.tooltip", "Text sent to players when they join (1 to 256 characters).");
        builder.add("true_testmod.config.welcomeColor", "Colour");
        builder.add("true_testmod.config.requestIntervalTicks", "Request interval (ticks)");
        builder.add("true_testmod.config.requestIntervalTicks.tooltip", "Minimum time between two server info requests of one player (20 ticks = 1 second).");
    }
}

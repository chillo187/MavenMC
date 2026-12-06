package net.mavenmc.weapons;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.mavenmc.weapons.dummy.TrainingDummies;
import net.mavenmc.weapons.hitmarker.HitMarkers;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** True Weapons: weapons for the True Combat movesets (spec docs/specs/TRUE_WEAPONS.md). */
public final class TrueWeapons implements ModInitializer {
    public static final String MOD_ID = "true_weapons";
    public static final ResourceKey<CreativeModeTab> CREATIVE_TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, id(MOD_ID));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        WeaponItems.register();
        RangedItems.register();
        TrainingDummies.register();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CREATIVE_TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + MOD_ID))
                .icon(() -> new ItemStack(WeaponItems.all().stream()
                        .filter(w -> w.kind() == WeaponKind.KATANA && w.material() == WeaponMaterial.DIAMOND)
                        .findFirst().orElseThrow().item()))
                .displayItems((parameters, output) -> {
                    WeaponItems.all().forEach(w -> output.accept(w.item()));
                    RangedItems.all().forEach(output::accept);
                    output.accept(TrainingDummies.ITEM);
                })
                .build());
        CombatIntegration.register();
        HitMarkers.register();
    }
}

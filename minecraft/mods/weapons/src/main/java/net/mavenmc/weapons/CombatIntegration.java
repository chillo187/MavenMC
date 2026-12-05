package net.mavenmc.weapons;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optional True Combat integration by data only (guide docs/guides/TRUE_COMBAT_WEAPONS.md): every weapon gets the
 * item component {@code true_combat:weapon = {type: ...}} as a default component. The component is looked up by its
 * id and decoded with its own codec, so True Weapons needs no code dependency on True Combat; without True Combat
 * nothing is added and the weapons fight like vanilla weapons.
 */
final class CombatIntegration {
    static final Identifier WEAPON_COMPONENT = Identifier.fromNamespaceAndPath("true_combat", "weapon");
    private static final Logger LOGGER = LoggerFactory.getLogger(TrueWeapons.MOD_ID);

    private CombatIntegration() {
    }

    static void register() {
        if (!FabricLoader.getInstance().isModLoaded("true_combat")) {
            return;
        }
        DefaultItemComponentEvents.MODIFY.register(context -> {
            DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(WEAPON_COMPONENT);
            if (type == null || type.codec() == null) {
                LOGGER.warn("True Combat is loaded but has no {} component; weapons get no combos", WEAPON_COMPONENT);
                return;
            }
            for (WeaponItems.Weapon weapon : WeaponItems.all()) {
                context.modify(weapon.item(), builder -> set(builder, type, weapon.kind().weaponType()));
            }
        });
    }

    private static <T> void set(DataComponentMap.Builder builder, DataComponentType<T> type, Identifier weaponType) {
        JsonObject json = new JsonObject();
        json.addProperty("type", weaponType.toString());
        builder.set(type, type.codec().parse(JsonOps.INSTANCE, json).getOrThrow());
    }
}

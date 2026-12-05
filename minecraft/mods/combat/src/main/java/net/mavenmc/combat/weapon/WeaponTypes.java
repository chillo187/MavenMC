package net.mavenmc.combat.weapon;

import java.util.Optional;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Registry of weapon types and the lookup "which weapon type does this item have" (plan section 3.2).
 *
 * <p>Order: (1) item component {@code true_combat:weapon}; (2) item tag {@code #<ns>:weapon_type/<name>} of a
 * registered type; (3) id suffix ({@code *_katana} → any registered type named {@code katana}), switchable;
 * (4) empty main hand → {@code true_combat:fists}.
 */
public final class WeaponTypes {
    public static final ResourceKey<Registry<WeaponType>> REGISTRY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "weapon_type"));
    public static final Identifier FISTS = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "fists");

    public static final DataComponentType<WeaponComponent> COMPONENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "weapon"),
            DataComponentType.<WeaponComponent>builder().persistent(WeaponComponent.CODEC)
                    .networkSynchronized(WeaponComponent.STREAM_CODEC).build());

    private WeaponTypes() {
    }

    /** Registers the data-driven registry (synced to clients) and the item component. Call once at start. */
    public static void initialize() {
        DynamicRegistries.registerSynced(REGISTRY, WeaponType.CODEC);
    }

    /** Item tag that assigns the given weapon type: {@code #<ns>:weapon_type/<name>}. */
    public static TagKey<Item> tag(Identifier type) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(type.getNamespace(), "weapon_type/" + type.getPath()));
    }

    /**
     * The weapon type of the item in the main hand, if any.
     *
     * @param byName also match item ids ending in {@code _<type name>} (fallback for other mods)
     */
    public static Optional<Holder.Reference<WeaponType>> of(RegistryAccess access, ItemStack stack, boolean byName) {
        Optional<Registry<WeaponType>> optional = access.lookup(REGISTRY);
        if (optional.isEmpty()) {
            return Optional.empty();
        }
        Registry<WeaponType> registry = optional.get();
        if (stack.isEmpty()) {
            return registry.get(FISTS);
        }
        WeaponComponent component = stack.get(COMPONENT);
        if (component != null) {
            return registry.get(component.type());
        }
        for (Holder.Reference<WeaponType> type : registry.listElements().toList()) {
            if (stack.is(tag(type.key().identifier()))) {
                return Optional.of(type);
            }
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        // Fallback for other mods' weapons only: vanilla items are assigned by tags (vanilla spears: tag
        // weapon_type/spear, owner decision 2026-12-05; their charge on the use key stays).
        if (byName && !itemId.getNamespace().equals("minecraft")) {
            String path = itemId.getPath();
            for (Holder.Reference<WeaponType> type : registry.listElements().toList()) {
                if (path.endsWith("_" + type.key().identifier().getPath())) {
                    return Optional.of(type);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * What a player attacks with: the main hand's weapon type and whether the off hand holds a weapon of the same
     * type (dual wielding, Epic Fight: two swords or two daggers).
     */
    public static Optional<Wielding> wielding(RegistryAccess access, LivingEntity entity, boolean byName) {
        return of(access, entity.getMainHandItem(), byName).map(main -> {
            ItemStack offHand = entity.getOffhandItem();
            boolean dual = !main.value().twoHanded() && main.value().dual().isPresent() && !offHand.isEmpty()
                    && !entity.getMainHandItem().isEmpty()
                    && of(access, offHand, byName).map(off -> off.key().equals(main.key())).orElse(false);
            return new Wielding(main, dual);
        });
    }

    /** The weapon type in the main hand and whether both hands wield it. */
    public record Wielding(Holder.Reference<WeaponType> holder, boolean dual) {
        public WeaponType type() {
            return holder.value();
        }

        public Moveset moveset() {
            return holder.value().moveset(dual);
        }
    }
}

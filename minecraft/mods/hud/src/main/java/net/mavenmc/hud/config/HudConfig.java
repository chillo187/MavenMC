package net.mavenmc.hud.config;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigMigration;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;
import net.mavenmc.hud.layout.Anchor;
import net.mavenmc.hud.layout.ModuleLayout;

/**
 * Settings of True HUD, stored in {@code config/true_hud.json} on the client.
 *
 * @param enabled            True HUD draws its modules
 * @param hudScale           global size of all modules in percent
 * @param inventoryLayout    arrangement of the 27 slots in the Inventory HUD
 * @param inventoryCompact   smaller slots without gaps in the Inventory HUD
 * @param durabilityStyle    how durability is shown (Armor, Equipment, Durability HUD)
 * @param warnPercent        durability in percent below which an item blinks as warning (0 = never)
 * @param ammoOnlyWithWeapon the Ammo HUD is only shown while holding a bow or crossbow
 * @param armorBesideHotbar  the Armor HUD is split beside the hotbar (helmet/chest left, legs/boots right)
 * @param hideVanillaEffects the vanilla effect icons (top right) are hidden while the Potion HUD is shown
 * @param potionStyle        look of the Potion HUD
 * @param totemCountInOffhand the number of totems is shown on the off-hand slot while a totem is held there
 * @param modules            layout per module id (built-in and from other mods); missing entries use the default
 */
public record HudConfig(boolean enabled, int hudScale, InventoryLayout inventoryLayout, boolean inventoryCompact,
                        DurabilityStyle durabilityStyle, int warnPercent, boolean ammoOnlyWithWeapon,
                        boolean armorBesideHotbar, boolean hideVanillaEffects, PotionStyle potionStyle,
                        boolean totemCountInOffhand, Map<String, ModuleLayout> modules) {
    public enum InventoryLayout {
        /** 9 columns, 3 rows (like the inventory screen). */
        HORIZONTAL,
        /** 3 columns, 9 rows. */
        VERTICAL
    }

    public enum DurabilityStyle {
        /** Remaining durability in percent, e.g. "92%". */
        PERCENT,
        /** Remaining durability points, e.g. "230". */
        VALUE,
        /** Only the bar under the item, no text. */
        BAR
    }

    public enum PotionStyle {
        /** Icon and remaining time (default, owner decision 2026-12-03). */
        ICON_TIME,
        /** Icon, name with level and remaining time. */
        ICON_NAME_TIME,
        /** Icon in a frame with the level, remaining time in a frame beside it. */
        BOXED
    }

    public static final String MOD_ID = "true_hud";

    /** Built-in module ids (never change after release) in drawing order. */
    public static final String INVENTORY = "true_hud:inventory";
    public static final String ARMOR = "true_hud:armor";
    public static final String POTION = "true_hud:potion";
    public static final String AMMO = "true_hud:ammo";
    public static final String DURABILITY = "true_hud:durability";

    /**
     * Ammo row right of the hotbar: the module has a fixed width of {@code AMMO_WIDTH} (4 cells) and starts
     * just right of the hotbar (hotbar half width 91); it still fits a 480 px wide GUI (1440 px window at GUI scale 3).
     */
    public static final int AMMO_WIDTH = 4 * 36;
    public static final int AMMO_OFFSET_X = 93 + AMMO_WIDTH / 2;
    /** Durability left of the off-hand slot (off-hand slot starts 120 px left of the centre), fixed width. */
    public static final int DURABILITY_WIDTH = 42;
    public static final int DURABILITY_OFFSET_X = -(123 + DURABILITY_WIDTH / 2);

    /**
     * Default layouts. Owner decisions: Armor and Potion HUD on at first, Inventory HUD off (2026-12-03); no
     * background except for the Inventory HUD; Armor HUD beside the hotbar like the reference.
     */
    public static final Map<String, ModuleLayout> BUILT_IN_DEFAULTS = Map.of(
            INVENTORY, ModuleLayout.at(false, Anchor.BOTTOM_RIGHT, 4, 4).withBackgroundOpacity(50),
            ARMOR, ModuleLayout.at(true, Anchor.BOTTOM_CENTER, 0, 3),
            POTION, ModuleLayout.at(true, Anchor.TOP_RIGHT, 4, 4),
            AMMO, ModuleLayout.at(false, Anchor.BOTTOM_CENTER, AMMO_OFFSET_X, 3),
            DURABILITY, ModuleLayout.at(false, Anchor.BOTTOM_CENTER, DURABILITY_OFFSET_X, 3));

    public static final HudConfig DEFAULTS = new HudConfig(true, 100, InventoryLayout.HORIZONTAL, false,
            DurabilityStyle.PERCENT, 10, true, true, true, PotionStyle.ICON_TIME, true, Map.of());

    public static final Codec<HudConfig> CODEC = RecordCodecBuilder.<HudConfig>create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "enabled", DEFAULTS.enabled()).forGetter(HudConfig::enabled),
            ConfigField.of(Codec.intRange(ModuleLayout.MIN_SCALE, ModuleLayout.MAX_SCALE), "hudScale", DEFAULTS.hudScale())
                    .forGetter(HudConfig::hudScale),
            ConfigField.of(ConfigField.enumCodec(InventoryLayout.class), "inventoryLayout", DEFAULTS.inventoryLayout())
                    .forGetter(HudConfig::inventoryLayout),
            ConfigField.of(Codec.BOOL, "inventoryCompact", DEFAULTS.inventoryCompact()).forGetter(HudConfig::inventoryCompact),
            ConfigField.of(ConfigField.enumCodec(DurabilityStyle.class), "durabilityStyle", DEFAULTS.durabilityStyle())
                    .forGetter(HudConfig::durabilityStyle),
            ConfigField.of(Codec.intRange(0, 50), "warnPercent", DEFAULTS.warnPercent()).forGetter(HudConfig::warnPercent),
            ConfigField.of(Codec.BOOL, "ammoOnlyWithWeapon", DEFAULTS.ammoOnlyWithWeapon()).forGetter(HudConfig::ammoOnlyWithWeapon),
            ConfigField.of(Codec.BOOL, "armorBesideHotbar", DEFAULTS.armorBesideHotbar()).forGetter(HudConfig::armorBesideHotbar),
            ConfigField.of(Codec.BOOL, "hideVanillaEffects", DEFAULTS.hideVanillaEffects()).forGetter(HudConfig::hideVanillaEffects),
            ConfigField.of(ConfigField.enumCodec(PotionStyle.class), "potionStyle", DEFAULTS.potionStyle()).forGetter(HudConfig::potionStyle),
            ConfigField.of(Codec.BOOL, "totemCountInOffhand", DEFAULTS.totemCountInOffhand()).forGetter(HudConfig::totemCountInOffhand),
            ConfigField.of(Codec.unboundedMap(Codec.STRING, ModuleLayout.CODEC), "modules", DEFAULTS.modules())
                    .forGetter(HudConfig::modules)
    ).apply(instance, HudConfig::new));

    /** Module entries whose saved values are reset by the version 1 → 2 migration. */
    private static final List<String> RESET_ENTRIES = List.of(INVENTORY, ARMOR, "true_hud:equipment", "true_hud:performance");

    /**
     * Version 2 (2026-12-03, before the first release): defaults changed after the owner's in-game check. Resets
     * the HUD size to 100 %, drops entries of removed modules and of modules with new default places, and removes
     * the saved background so the new default (none) applies.
     */
    public static final ConfigSpec<HudConfig> SPEC = new ConfigSpec<>(MOD_ID, 5, CODEC, DEFAULTS, List.of(
            new ConfigMigration(1, json -> {
                json.addProperty("hudScale", 100);
                if (json.has("modules") && json.get("modules").isJsonObject()) {
                    JsonObject modules = json.getAsJsonObject("modules");
                    RESET_ENTRIES.forEach(modules::remove);
                    for (String id : modules.keySet()) {
                        if (modules.get(id).isJsonObject()) {
                            modules.getAsJsonObject(id).remove("backgroundOpacity");
                        }
                    }
                }
                return json;
            }),
            // Version 3 (2026-12-03, before the first release): new default places for Ammo and Durability HUD
            // (no overlap with the off-hand slot and the armor). Keeps whether the module is shown.
            new ConfigMigration(2, json -> {
                if (json.has("modules") && json.get("modules").isJsonObject()) {
                    JsonObject modules = json.getAsJsonObject("modules");
                    for (String id : List.of(AMMO, DURABILITY)) {
                        if (modules.has(id) && modules.get(id).isJsonObject()) {
                            ModuleLayout place = BUILT_IN_DEFAULTS.get(id);
                            JsonObject entry = modules.getAsJsonObject(id);
                            entry.addProperty("anchor", place.anchor().name());
                            entry.addProperty("offsetX", place.offsetX());
                            entry.addProperty("offsetY", place.offsetY());
                        }
                    }
                }
                return json;
            }),
            // Version 4 (2026-12-03, before the first release): Ping HUD removed (owner decision).
            new ConfigMigration(3, json -> {
                if (json.has("modules") && json.get("modules").isJsonObject()) {
                    json.getAsJsonObject("modules").remove("true_hud:ping");
                }
                return json;
            }),
            // Version 5 (2026-12-08): Armor HUD in the reference layout (hands, armor and quiver beside the
            // hotbar, 4 rows from the hotbar row up). A saved Armor HUD still at the old default place moves to
            // the new one; a place the player chose is kept.
            new ConfigMigration(4, json -> {
                if (json.has("modules") && json.get("modules").isJsonObject()) {
                    JsonObject modules = json.getAsJsonObject("modules");
                    if (modules.has(ARMOR) && modules.get(ARMOR).isJsonObject()) {
                        JsonObject armor = modules.getAsJsonObject(ARMOR);
                        boolean oldPlace = "BOTTOM_CENTER".equals(armor.has("anchor") ? armor.get("anchor").getAsString() : "")
                                && armor.has("offsetX") && armor.get("offsetX").getAsInt() == 0
                                && armor.has("offsetY") && armor.get("offsetY").getAsInt() == 23;
                        if (oldPlace) {
                            armor.addProperty("offsetY", 3);
                        }
                    }
                }
                return json;
            })));

    /** Opens the HUD editor; set by the client entrypoint (this class has no access to client code). */
    private static volatile Runnable editorOpener = () -> {
    };

    public static void setEditorOpener(Runnable opener) {
        editorOpener = opener;
    }

    public static final SettingsSchema<HudConfig> SETTINGS = SettingsSchema.builder(HudConfig.class)
            .category("general")
            .action("openEditor", () -> editorOpener.run())
            .toggle("enabled", HudConfig::enabled, HudConfig::withEnabled)
            .intRange("hudScale", ModuleLayout.MIN_SCALE, ModuleLayout.MAX_SCALE, HudConfig::hudScale, HudConfig::withHudScale)
            .category("modules")
            .toggle("module.inventory", c -> c.visible(INVENTORY), (c, v) -> c.withVisible(INVENTORY, v))
            .toggle("module.armor", c -> c.visible(ARMOR), (c, v) -> c.withVisible(ARMOR, v))
            .toggle("module.potion", c -> c.visible(POTION), (c, v) -> c.withVisible(POTION, v))
            .toggle("module.ammo", c -> c.visible(AMMO), (c, v) -> c.withVisible(AMMO, v))
            .toggle("module.durability", c -> c.visible(DURABILITY), (c, v) -> c.withVisible(DURABILITY, v))
            .category("effects")
            .choice("potionStyle", PotionStyle.class, HudConfig::potionStyle, HudConfig::withPotionStyle)
            .toggle("hideVanillaEffects", HudConfig::hideVanillaEffects, HudConfig::withHideVanillaEffects)
            .category("inventory")
            .choice("inventoryLayout", InventoryLayout.class, HudConfig::inventoryLayout, HudConfig::withInventoryLayout)
            .toggle("inventoryCompact", HudConfig::inventoryCompact, HudConfig::withInventoryCompact)
            .category("items")
            .choice("durabilityStyle", DurabilityStyle.class, HudConfig::durabilityStyle, HudConfig::withDurabilityStyle)
            .intRange("warnPercent", 0, 50, HudConfig::warnPercent, HudConfig::withWarnPercent)
            .toggle("armorBesideHotbar", HudConfig::armorBesideHotbar, HudConfig::withArmorBesideHotbar)
            .toggle("ammoOnlyWithWeapon", HudConfig::ammoOnlyWithWeapon, HudConfig::withAmmoOnlyWithWeapon)
            .toggle("totemCountInOffhand", HudConfig::totemCountInOffhand, HudConfig::withTotemCountInOffhand)
            .build();

    public HudConfig {
        modules = Map.copyOf(modules);
    }

    /** Layout of a module: the saved one, else the given default. */
    public ModuleLayout layout(String moduleId, ModuleLayout fallback) {
        return modules.getOrDefault(moduleId, fallback);
    }

    /** Layout of a built-in module. */
    public ModuleLayout layout(String builtInModuleId) {
        ModuleLayout fallback = BUILT_IN_DEFAULTS.get(builtInModuleId);
        if (fallback == null) {
            throw new IllegalArgumentException("not a built-in module: " + builtInModuleId);
        }
        return layout(builtInModuleId, fallback);
    }

    public boolean visible(String builtInModuleId) {
        return layout(builtInModuleId).visible();
    }

    public HudConfig withEnabled(boolean v) {
        return new HudConfig(v, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withHudScale(int v) {
        return new HudConfig(enabled, v, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withInventoryLayout(InventoryLayout v) {
        return new HudConfig(enabled, hudScale, v, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withInventoryCompact(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, v, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withDurabilityStyle(DurabilityStyle v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, v, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withWarnPercent(int v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, v, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withAmmoOnlyWithWeapon(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, v, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withArmorBesideHotbar(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, v, hideVanillaEffects, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withHideVanillaEffects(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, v, potionStyle, totemCountInOffhand, modules);
    }

    public HudConfig withPotionStyle(PotionStyle v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, v, totemCountInOffhand, modules);
    }

    public HudConfig withTotemCountInOffhand(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, v, modules);
    }

    public HudConfig withLayout(String moduleId, ModuleLayout layout) {
        Map<String, ModuleLayout> changed = new HashMap<>(modules);
        changed.put(moduleId, layout);
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, ammoOnlyWithWeapon, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, changed);
    }

    public HudConfig withVisible(String builtInModuleId, boolean value) {
        return withLayout(builtInModuleId, layout(builtInModuleId).withVisible(value));
    }
}

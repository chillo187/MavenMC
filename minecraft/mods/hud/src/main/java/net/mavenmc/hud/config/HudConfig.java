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
 * @param armorBesideHotbar  the Armor HUD is split beside the hotbar (hands, armor and quiver; reference layout)
 * @param hideVanillaEffects the vanilla effect icons (top right) are hidden while the Potion HUD is shown
 * @param potionStyle        look of the Potion HUD
 * @param totemCountInOffhand the number of totems is shown on the off-hand slot while a totem is held there
 * @param modules            layout per module id (built-in and from other mods); missing entries use the default
 * @param pickups            settings of the Pick-up Notifier
 */
public record HudConfig(boolean enabled, int hudScale, InventoryLayout inventoryLayout, boolean inventoryCompact,
                        DurabilityStyle durabilityStyle, int warnPercent,
                        boolean armorBesideHotbar, boolean hideVanillaEffects, PotionStyle potionStyle,
                        boolean totemCountInOffhand, Map<String, ModuleLayout> modules,
                        PickupSettings pickups) {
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
        BOXED,
        /**
         * Vanilla effect tiles with a small bar for the remaining time, coloured like the effect (like the mod
         * Status Effect Bars, owner request 2026-12-10).
         */
        BARS
    }

    public static final String MOD_ID = "true_hud";

    /** Built-in module ids (never change after release) in drawing order. */
    public static final String INVENTORY = "true_hud:inventory";
    public static final String ARMOR = "true_hud:armor";
    public static final String POTION = "true_hud:potion";
    public static final String INSPECTOR = "true_hud:inspector";
    public static final String PICKUPS = "true_hud:pickups";
    /**
     * Default layouts. Owner decisions: Armor and Potion HUD on at first, Inventory HUD off (2026-12-03); no
     * background except for the Inventory HUD; Armor HUD beside the hotbar like the reference.
     */
    public static final Map<String, ModuleLayout> BUILT_IN_DEFAULTS = Map.of(
            INVENTORY, ModuleLayout.at(false, Anchor.BOTTOM_RIGHT, 4, 4).withBackgroundOpacity(50),
            ARMOR, ModuleLayout.at(true, Anchor.BOTTOM_CENTER, 0, 3),
            POTION, ModuleLayout.at(true, Anchor.TOP_RIGHT, 4, 4),
            // Like Jade: top centre, dark background (Jade overlay alpha 0.7), shown by default (owner decision).
            INSPECTOR, ModuleLayout.at(true, Anchor.TOP_CENTER, 0, 2).withBackgroundOpacity(70),
            // Flush in the bottom right corner (owner check 2026-12-10); each entry has its own background.
            PICKUPS, ModuleLayout.at(true, Anchor.BOTTOM_RIGHT, 0, 0));

    public static final HudConfig DEFAULTS = new HudConfig(true, 100, InventoryLayout.HORIZONTAL, false,
            DurabilityStyle.PERCENT, 10, true, true, PotionStyle.ICON_TIME, true, Map.of(), PickupSettings.DEFAULTS);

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
            ConfigField.of(Codec.BOOL, "armorBesideHotbar", DEFAULTS.armorBesideHotbar()).forGetter(HudConfig::armorBesideHotbar),
            ConfigField.of(Codec.BOOL, "hideVanillaEffects", DEFAULTS.hideVanillaEffects()).forGetter(HudConfig::hideVanillaEffects),
            ConfigField.of(ConfigField.enumCodec(PotionStyle.class), "potionStyle", DEFAULTS.potionStyle()).forGetter(HudConfig::potionStyle),
            ConfigField.of(Codec.BOOL, "totemCountInOffhand", DEFAULTS.totemCountInOffhand()).forGetter(HudConfig::totemCountInOffhand),
            ConfigField.of(Codec.unboundedMap(Codec.STRING, ModuleLayout.CODEC), "modules", DEFAULTS.modules())
                    .forGetter(HudConfig::modules),
            ConfigField.of(PickupSettings.CODEC, "pickups", DEFAULTS.pickups()).forGetter(HudConfig::pickups)
    ).apply(instance, HudConfig::new));

    /** Module entries whose saved values are reset by the version 1 → 2 migration. */
    private static final List<String> RESET_ENTRIES = List.of(INVENTORY, ARMOR, "true_hud:equipment", "true_hud:performance");

    /**
     * Version 2 (2026-12-03, before the first release): defaults changed after the owner's in-game check. Resets
     * the HUD size to 100 %, drops entries of removed modules and of modules with new default places, and removes
     * the saved background so the new default (none) applies.
     */
    public static final ConfigSpec<HudConfig> SPEC = new ConfigSpec<>(MOD_ID, 7, CODEC, DEFAULTS, List.of(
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
                    for (String id : List.of("true_hud:ammo", "true_hud:durability")) {
                        if (modules.has(id) && modules.get(id).isJsonObject()) {
                            // Places of version 3 (both modules were removed in version 6).
                            JsonObject entry = modules.getAsJsonObject(id);
                            entry.addProperty("anchor", "BOTTOM_CENTER");
                            entry.addProperty("offsetX", id.endsWith("ammo") ? 165 : -144);
                            entry.addProperty("offsetY", 3);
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
            }),
            // Version 6 (2026-12-08, owner check): the separate Ammo HUD and Durability HUD are removed – the Armor
            // HUD shows the held item and the quiver, so they appeared twice.
            new ConfigMigration(5, json -> {
                if (json.has("modules") && json.get("modules").isJsonObject()) {
                    JsonObject modules = json.getAsJsonObject("modules");
                    modules.remove("true_hud:ammo");
                    modules.remove("true_hud:durability");
                }
                json.remove("ammoOnlyWithWeapon");
                return json;
            }),
            // Version 7 (2026-12-10, owner check): the Pick-up Notifier sits flush in the bottom right corner. A saved
            // entry still at the old default place (8/24) moves there; a place the player chose is kept.
            new ConfigMigration(6, json -> {
                if (json.has("modules") && json.get("modules").isJsonObject()) {
                    JsonObject modules = json.getAsJsonObject("modules");
                    if (modules.has(PICKUPS) && modules.get(PICKUPS).isJsonObject()) {
                        JsonObject pickups = modules.getAsJsonObject(PICKUPS);
                        boolean oldPlace = "BOTTOM_RIGHT".equals(pickups.has("anchor") ? pickups.get("anchor").getAsString() : "")
                                && pickups.has("offsetX") && pickups.get("offsetX").getAsInt() == 8
                                && pickups.has("offsetY") && pickups.get("offsetY").getAsInt() == 24;
                        if (oldPlace) {
                            pickups.addProperty("offsetX", 0);
                            pickups.addProperty("offsetY", 0);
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
            .toggle("module.inspector", c -> c.visible(INSPECTOR), (c, v) -> c.withVisible(INSPECTOR, v))
            .toggle("module.pickups", c -> c.visible(PICKUPS), (c, v) -> c.withVisible(PICKUPS, v))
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
            .toggle("totemCountInOffhand", HudConfig::totemCountInOffhand, HudConfig::withTotemCountInOffhand)
            .category("pickups")
            .toggle("pickupItems", c -> c.pickups().items(), (c, v) -> c.withPickups(c.pickups().withItems(v)))
            .toggle("pickupExperience", c -> c.pickups().experience(), (c, v) -> c.withPickups(c.pickups().withExperience(v)))
            .toggle("pickupArrows", c -> c.pickups().arrows(), (c, v) -> c.withPickups(c.pickups().withArrows(v)))
            .toggle("pickupDisableInCreative", c -> c.pickups().disableInCreative(), (c, v) -> c.withPickups(c.pickups().withDisableInCreative(v)))
            .text("pickupHiddenItems", PickupSettings.MAX_HIDDEN_LENGTH, c -> c.pickups().hiddenItems(), (c, v) -> c.withPickups(c.pickups().withHiddenItems(v)))
            .toggle("pickupShowIcon", c -> c.pickups().showIcon(), (c, v) -> c.withPickups(c.pickups().withShowIcon(v)))
            .toggle("pickupShowName", c -> c.pickups().showName(), (c, v) -> c.withPickups(c.pickups().withShowName(v)))
            .choice("pickupAmount", PickupSettings.AmountStyle.class, c -> c.pickups().amount(), (c, v) -> c.withPickups(c.pickups().withAmount(v)))
            .toggle("pickupShowSingleCount", c -> c.pickups().showSingleCount(), (c, v) -> c.withPickups(c.pickups().withShowSingleCount(v)))
            .toggle("pickupInventoryTotal", c -> c.pickups().inventoryTotal(), (c, v) -> c.withPickups(c.pickups().withInventoryTotal(v)))
            .toggle("pickupRarityColor", c -> c.pickups().rarityColor(), (c, v) -> c.withPickups(c.pickups().withRarityColor(v)))
            .choice("pickupBackground", PickupSettings.Background.class, c -> c.pickups().background(), (c, v) -> c.withPickups(c.pickups().withBackground(v)))
            .choice("pickupCombine", PickupSettings.Combine.class, c -> c.pickups().combine(), (c, v) -> c.withPickups(c.pickups().withCombine(v)))
            .intRange("pickupDisplayTicks", PickupSettings.MIN_TICKS, PickupSettings.MAX_TICKS, c -> c.pickups().displayTicks(), (c, v) -> c.withPickups(c.pickups().withDisplayTicks(v)))
.toggle("pickupPulse", c -> c.pickups().journal().pulse(), (c, v) -> c.withPickups(c.pickups().withJournal(c.pickups().journal().withPulse(v))))
            .intRange("pickupVariousLimit", 0, PickupSettings.JournalOptions.MAX_VARIOUS, c -> c.pickups().journal().variousLimit(), (c, v) -> c.withPickups(c.pickups().withJournal(c.pickups().journal().withVariousLimit(v))))
            .toggle("pickupShortNumbers", c -> c.pickups().journal().shortNumbers(), (c, v) -> c.withPickups(c.pickups().withJournal(c.pickups().journal().withShortNumbers(v))))
            .toggle("pickupHideCommon", c -> c.pickups().journal().hideCommon(), (c, v) -> c.withPickups(c.pickups().withJournal(c.pickups().journal().withHideCommon(v))))
            .toggle("pickupFadeOut", c -> c.pickups().fadeOut(), (c, v) -> c.withPickups(c.pickups().withFadeOut(v)))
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

    public HudConfig withPickups(PickupSettings v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, v);
    }

    public HudConfig withEnabled(boolean v) {
        return new HudConfig(v, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withHudScale(int v) {
        return new HudConfig(enabled, v, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withInventoryLayout(InventoryLayout v) {
        return new HudConfig(enabled, hudScale, v, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withInventoryCompact(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, v, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withDurabilityStyle(DurabilityStyle v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, v, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withWarnPercent(int v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, v, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, pickups);
    }


    public HudConfig withArmorBesideHotbar(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, v, hideVanillaEffects, potionStyle, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withHideVanillaEffects(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, v, potionStyle, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withPotionStyle(PotionStyle v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, v, totemCountInOffhand, modules, pickups);
    }

    public HudConfig withTotemCountInOffhand(boolean v) {
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, v, modules, pickups);
    }

    public HudConfig withLayout(String moduleId, ModuleLayout layout) {
        Map<String, ModuleLayout> changed = new HashMap<>(modules);
        changed.put(moduleId, layout);
        return new HudConfig(enabled, hudScale, inventoryLayout, inventoryCompact, durabilityStyle, warnPercent, armorBesideHotbar, hideVanillaEffects, potionStyle, totemCountInOffhand, changed, pickups);
    }

    public HudConfig withVisible(String builtInModuleId, boolean value) {
        return withLayout(builtInModuleId, layout(builtInModuleId).withVisible(value));
    }
}

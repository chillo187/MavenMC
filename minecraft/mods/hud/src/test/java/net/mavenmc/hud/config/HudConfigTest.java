package net.mavenmc.hud.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.mavenmc.core.config.ConfigLoader;
import net.mavenmc.core.config.ConfigResult;
import net.mavenmc.hud.layout.Anchor;
import net.mavenmc.hud.layout.ModuleLayout;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HudConfigTest {
    @TempDir
    Path dir;

    @Test
    void defaultsAreValidAndOnlyArmorAndPotionAreOn() {
        assertTrue(ConfigLoader.validate(HudConfig.SPEC, HudConfig.DEFAULTS).isEmpty());
        assertTrue(HudConfig.DEFAULTS.enabled());
        assertEquals(100, HudConfig.DEFAULTS.hudScale());
        assertTrue(HudConfig.DEFAULTS.visible(HudConfig.ARMOR));
        assertTrue(HudConfig.DEFAULTS.visible(HudConfig.POTION));
        assertFalse(HudConfig.DEFAULTS.visible(HudConfig.INVENTORY));
        assertTrue(HudConfig.DEFAULTS.armorBesideHotbar());
        assertTrue(HudConfig.DEFAULTS.hideVanillaEffects());
        assertEquals(HudConfig.PotionStyle.ICON_TIME, HudConfig.DEFAULTS.potionStyle());
        assertTrue(HudConfig.DEFAULTS.totemCountInOffhand());
        assertEquals(0, HudConfig.DEFAULTS.layout(HudConfig.ARMOR).backgroundOpacity(), "no background (owner check 2026-12-03)");
        assertEquals(50, HudConfig.DEFAULTS.layout(HudConfig.INVENTORY).backgroundOpacity());
        assertFalse(HudConfig.DEFAULTS.visible(HudConfig.AMMO));
        assertFalse(HudConfig.DEFAULTS.visible(HudConfig.DURABILITY));
        assertEquals(HudConfig.DurabilityStyle.PERCENT, HudConfig.DEFAULTS.durabilityStyle());
    }

    @Test
    void layoutsOfAllModulesRoundTripThroughTheFile() {
        Path file = dir.resolve("true_hud.json");
        ModuleLayout custom = new ModuleLayout(true, Anchor.BOTTOM_RIGHT, 12, -3, 150, 0, 0x55FFAA);
        HudConfig config = HudConfig.DEFAULTS.withHudScale(90)
                .withInventoryLayout(HudConfig.InventoryLayout.VERTICAL)
                .withInventoryCompact(true)
                .withDurabilityStyle(HudConfig.DurabilityStyle.VALUE)
                .withWarnPercent(25)
                .withAmmoOnlyWithWeapon(false)
                .withArmorBesideHotbar(false)
                .withHideVanillaEffects(false)
                .withPotionStyle(HudConfig.PotionStyle.BOXED)
                .withTotemCountInOffhand(false)
                .withVisible(HudConfig.AMMO, true)
                .withLayout("other_mod:dodge", custom);

        assertTrue(ConfigLoader.save(file, HudConfig.SPEC, config));
        ConfigResult<HudConfig> loaded = ConfigLoader.load(file, HudConfig.SPEC);

        assertEquals(config, loaded.value());
        assertTrue(loaded.value().visible(HudConfig.AMMO));
        assertEquals(custom, loaded.value().layout("other_mod:dodge", ModuleLayout.at(false, Anchor.CENTER, 0, 0)));
    }

    @Test
    void colourIsWrittenAsHexAndPartialEntriesUseDefaults() throws IOException {
        Path file = dir.resolve("true_hud.json");
        Files.writeString(file, "{\"schemaVersion\": 5, \"modules\": {\"true_hud:ammo\": {\"visible\": true, \"textColor\": \"#ff8800\"}}}",
                StandardCharsets.UTF_8);

        ModuleLayout layout = ConfigLoader.load(file, HudConfig.SPEC).value().layout(HudConfig.AMMO);

        assertTrue(layout.visible());
        assertEquals(0xFF8800, layout.textColor());
        assertEquals(Anchor.TOP_LEFT, layout.anchor());
        assertEquals(100, layout.scale());
        assertEquals(0xFFFF8800, layout.textArgb());

        ConfigLoader.save(file, HudConfig.SPEC, HudConfig.DEFAULTS.withLayout(HudConfig.AMMO, layout));
        assertTrue(Files.readString(file).contains("\"#FF8800\""));
    }

    @Test
    void backgroundOpacityBecomesAlpha() {
        assertEquals(0x80000000, ModuleLayout.at(true, Anchor.TOP_LEFT, 0, 0).withBackgroundOpacity(50).backgroundArgb());
        assertEquals(0, ModuleLayout.at(true, Anchor.TOP_LEFT, 0, 0).backgroundArgb(), "no background by default");
        assertEquals(0, ModuleLayout.at(true, Anchor.TOP_LEFT, 0, 0).withScale(100).withVisible(false)
                .backgroundArgb() & 0x00FFFFFF);
        assertEquals(0xFF000000, new ModuleLayout(true, Anchor.TOP_LEFT, 0, 0, 100, 100, 0).backgroundArgb());
    }

    @Test
    void version1FilesGetTheNewDefaults() throws IOException {
        Path file = dir.resolve("true_hud.json");
        Files.writeString(file, """
                {"schemaVersion": 1, "hudScale": 50, "modules": {
                  "true_hud:inventory": {"visible": true, "backgroundOpacity": 50},
                  "true_hud:armor": {"visible": true, "anchor": "MIDDLE_LEFT", "backgroundOpacity": 50},
                  "true_hud:equipment": {"visible": true},
                  "true_hud:ammo": {"visible": true, "anchor": "BOTTOM_CENTER", "offsetX": 112, "backgroundOpacity": 50}
                }}""", StandardCharsets.UTF_8);

        HudConfig config = ConfigLoader.load(file, HudConfig.SPEC).value();

        assertEquals(100, config.hudScale());
        assertEquals(HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.ARMOR), config.layout(HudConfig.ARMOR));
        assertFalse(config.visible(HudConfig.INVENTORY));
        assertFalse(config.modules().containsKey("true_hud:equipment"));
        assertTrue(config.visible(HudConfig.AMMO), "the player's choice to show ammo is kept");
        assertEquals(0, config.layout(HudConfig.AMMO).backgroundOpacity());
        assertEquals(HudConfig.AMMO_OFFSET_X, config.layout(HudConfig.AMMO).offsetX(), "v3 moves ammo beside the hotbar");
    }

    @Test
    void ammoAndDurabilityDoNotOverlapHotbarOrOffhandSlot() {
        int screen = 480;
        int centre = screen / 2;
        ModuleLayout ammo = HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.AMMO);
        var ammoRect = net.mavenmc.hud.layout.LayoutMath.place(ammo.anchor(), ammo.offsetX(), ammo.offsetY(),
                HudConfig.AMMO_WIDTH + 4, 20, screen, 270);
        assertTrue(ammoRect.x() >= centre + 91, "ammo starts right of the hotbar: " + ammoRect);
        assertTrue(ammoRect.right() <= screen, "ammo is not pushed back by the screen edge: " + ammoRect);
        ModuleLayout durability = HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.DURABILITY);
        var durabilityRect = net.mavenmc.hud.layout.LayoutMath.place(durability.anchor(), durability.offsetX(), durability.offsetY(),
                HudConfig.DURABILITY_WIDTH + 4, 20, screen, 270);
        assertTrue(durabilityRect.right() <= centre - 120, "durability ends left of the off-hand slot: " + durabilityRect);
    }

    @Test
    void version4ArmorAtTheOldDefaultPlaceMovesToTheReferenceLayout() throws IOException {
        Path file = dir.resolve("true_hud.json");
        Files.writeString(file, """
                {"schemaVersion": 4, "modules": {
                  "true_hud:armor": {"visible": true, "anchor": "BOTTOM_CENTER", "offsetX": 0, "offsetY": 23},
                  "true_hud:ammo": {"visible": true, "anchor": "TOP_LEFT", "offsetX": 0, "offsetY": 23}
                }}""", StandardCharsets.UTF_8);

        HudConfig config = ConfigLoader.load(file, HudConfig.SPEC).value();

        assertEquals(3, config.layout(HudConfig.ARMOR).offsetY());
        assertEquals(23, config.layout(HudConfig.AMMO).offsetY(), "other modules are untouched");
    }
}

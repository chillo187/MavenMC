package net.mavenmc.healthbar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Set;
import net.mavenmc.healthbar.bar.BarType;
import net.mavenmc.healthbar.bar.BossColor;
import net.mavenmc.healthbar.bar.BossStyle;
import net.mavenmc.healthbar.bar.NameColor;
import net.mavenmc.healthbar.bar.NumberFont;
import org.junit.jupiter.api.Test;

class HealthBarConfigTest {
    @Test
    void defaultsFollowTheOwnerDecisions() {
        HealthBarConfig d = HealthBarConfig.DEFAULTS;
        assertEquals(BarType.TYPE_1, d.barType());
        assertEquals(24, d.range());
        assertTrue(d.showHovered() && d.showDamaged() && !d.showAggressive() && !d.showAlways());
        assertTrue(d.hostile() && d.passive() && d.pets() && !d.players() && !d.self());
        assertEquals(BossStyle.VANILLA, d.bossStyle());
        assertTrue(!d.bossHead());
        assertTrue(d.blacklistIds().containsAll(Set.of("minecraft:ender_dragon", "minecraft:wither", "true_weapons:training_dummy")));
    }

    @Test
    void roundTripAndMissingFieldsUseDefaults() {
        HealthBarConfig changed = HealthBarConfig.DEFAULTS.with(b -> {
            b.barType = BarType.TYPE_6;
            b.scale = 150;
            b.bossStyle = BossStyle.NAMELESS_GUARDIAN;
            b.bossHead = true;
            b.bossColor = BossColor.RED;
            b.bossNameColor = NameColor.GOLD;
            b.numberFont = NumberFont.IMPACT;
            b.numberDecimals = false;
        });
        JsonObject json = HealthBarConfig.CODEC.encodeStart(JsonOps.INSTANCE, changed).getOrThrow().getAsJsonObject();
        assertEquals(changed, HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        JsonObject partial = new JsonObject();
        partial.addProperty("range", 40);
        HealthBarConfig parsed = HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, partial).getOrThrow();
        assertEquals(40, parsed.range());
        assertEquals(BarType.TYPE_1, parsed.barType());
    }

    @Test
    void removedBossStylesFallBack() {
        JsonObject json = new JsonObject();
        json.addProperty("bossStyle", "soulfire");
        json.addProperty("range", 30);
        HealthBarConfig parsed = HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(BossStyle.INFERNO, parsed.bossStyle());
        assertEquals(30, parsed.range());
        json.addProperty("bossStyle", "frost");
        assertEquals(BossStyle.VANILLA, HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().bossStyle());
        assertEquals(BossColor.AUTO, HealthBarConfig.DEFAULTS.bossColor());
        json.addProperty("numberFont", "outline");
        assertEquals(NumberFont.IMPACT, HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().numberFont());
        json.addProperty("barType", "type_15");
        assertEquals(BarType.TYPE_8, HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().barType());
        assertEquals(NameColor.AUTO, HealthBarConfig.DEFAULTS.bossNameColor());
        assertTrue(!HealthBarConfig.DEFAULTS.miniBoss());
        assertEquals(java.util.Set.of("minecraft:warden", "minecraft:elder_guardian", "minecraft:ravager"),
                HealthBarConfig.DEFAULTS.miniBossIds());
    }

    @Test
    void blacklistAcceptsShortNamesAndSpaces() {
        HealthBarConfig c = HealthBarConfig.DEFAULTS.with(b -> b.blacklist = " cow ,Minecraft:Pig,, mymod:boss ");
        assertEquals(Set.of("minecraft:cow", "minecraft:pig", "mymod:boss"), c.blacklistIds());
    }

    @Test
    void resetBossOnlyResetsBossFields() {
        HealthBarConfig c = HealthBarConfig.DEFAULTS.with(b -> {
            b.bossStyle = BossStyle.ABYSS;
            b.bossHead = true;
            b.scale = 150;
        }).resetBoss();
        assertEquals(BossStyle.VANILLA, c.bossStyle());
        assertEquals(150, c.scale());
        assertEquals(BossStyle.IMMORTAL, HealthBarConfig.DEFAULTS.with(b -> b.bossStyle = BossStyle.IMMORTAL).resetBars().bossStyle());
    }

    @Test
    void builderClampsValues() {
        HealthBarConfig c = HealthBarConfig.DEFAULTS.with(b -> {
            b.scale = 9999;
            b.range = 0;
        });
        assertEquals(HealthBarConfig.MAX_SCALE, c.scale());
        assertEquals(HealthBarConfig.MIN_RANGE, c.range());
    }
}

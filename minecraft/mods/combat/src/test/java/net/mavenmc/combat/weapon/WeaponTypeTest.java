package net.mavenmc.combat.weapon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class WeaponTypeTest {
    private static WeaponType load(String name) throws Exception {
        try (var in = WeaponTypeTest.class.getResourceAsStream("/data/true_combat/true_combat/weapon_type/" + name + ".json")) {
            var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return WeaponType.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        }
    }

    @Test
    void shippedWeaponTypesParse() throws Exception {
        WeaponType sword = load("sword");
        assertEquals(4, sword.combo().size(), "Epic Fight sword combo");
        assertEquals(1.25F, sword.combo().get(3).damage(), "combo finisher");
        assertEquals(2, sword.combo().getFirst().fadeTicks());
        assertEquals(2, load("axe").combo().size());
        assertEquals(HitShape.THRUST, load("fists").combo().getFirst().shape());
        for (String type : new String[]{"greatsword", "longsword", "dagger", "katana", "tachi", "spear", "trident"}) {
            assertTrue(load(type).combo().size() >= 2, type);
        }
    }

    @Test
    void attackSpeedsFollowEpicFight() throws Exception {
        assertEquals(1.0F, load("greatsword").attackSpeed(), "greatsword: slow");
        assertEquals(2.4F, load("dagger").attackSpeed(), "dagger: fast");
        assertEquals(1.0F, load("sword").playSpeed(1.6), 1.0E-6, "an iron sword plays at Epic Fight's speed");
        assertEquals(1.6F, load("greatsword").playSpeed(1.6), 1.0E-6, "a light item with the greatsword type plays faster");
    }

    @Test
    void stancesFollowEpicFight() throws Exception {
        Stance greatsword = load("greatsword").stance().orElseThrow();
        assertEquals("true_combat:ef_hold_greatsword", greatsword.animation(Stance.Motion.IDLE).orElseThrow().toString());
        assertEquals("true_combat:ef_run_greatsword", greatsword.animation(Stance.Motion.RUN).orElseThrow().toString());
        Stance tachi = load("tachi").stance().orElseThrow();
        assertEquals(tachi.animation(Stance.Motion.WALK), tachi.animation(Stance.Motion.RUN), "run falls back to walk");
        assertEquals("true_combat:ef_idle", load("sword").stance().orElseThrow().animation(Stance.Motion.IDLE).orElseThrow().toString(),
                "one-handed weapons use Epic Fight's general stance");
        assertTrue(load("fists").stance().isEmpty(), "the empty hand keeps the vanilla poses");
        Stance minimal = new Stance(Identifier.parse("x:idle"), Optional.empty(), Optional.empty(), Optional.empty());
        assertEquals(minimal.animation(Stance.Motion.IDLE), minimal.animation(Stance.Motion.RUN), "run falls back to idle");
        assertTrue(minimal.animation(Stance.Motion.SNEAK).isEmpty(), "no sneak animation: vanilla sneak pose");
    }

    @Test
    void everyReferencedAnimationExists() throws Exception {
        Set<String> animations = new HashSet<>();
        for (String file : new String[]{"epicfight_combat", "epicfight_stances"}) {
            try (var in = WeaponTypeTest.class.getResourceAsStream("/assets/true_combat/player_animations/" + file + ".json")) {
                JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                        .getAsJsonObject("animations").keySet().forEach(name -> animations.add("true_combat:" + name));
            }
        }
        for (String type : new String[]{"sword", "axe", "fists", "greatsword", "longsword", "dagger", "katana", "tachi", "spear", "trident"}) {
            WeaponType weapon = load(type);
            weapon.combo().forEach(attack -> assertTrue(animations.contains(attack.animation().toString()), attack.animation().toString()));
            weapon.stance().ifPresent(stance -> {
                for (Stance.Motion motion : Stance.Motion.values()) {
                    stance.animation(motion).ifPresent(id -> assertTrue(animations.contains(id.toString()), id.toString()));
                }
            });
        }
    }

    @Test
    void optionalFieldsHaveDefaults() {
        var json = JsonParser.parseString("{\"combo\": [{\"animation\": \"x:y\"}]}");
        WeaponType type = WeaponType.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        WeaponAttack attack = type.combo().getFirst();
        assertEquals(3.0F, type.reach());
        assertEquals(1.0F, attack.duration());
        assertEquals(HitShape.HORIZONTAL, attack.shape());
        assertEquals(1, attack.maxTargets());
        assertTrue(!type.twoHanded());
        assertTrue(type.stance().isEmpty());
    }
}

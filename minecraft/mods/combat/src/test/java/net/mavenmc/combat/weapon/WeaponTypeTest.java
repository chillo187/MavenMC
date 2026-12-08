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
        assertEquals(5, sword.combo().size(), "5-hit sword combo");
        assertEquals(1.2F, sword.combo().get(4).damage(), 1.0E-6, "combo finisher");
        assertEquals(3, sword.combo().getFirst().fadeTicks(), "transition 0.15 s");
        assertEquals(2, sword.maxTargets(), "a sword hits up to 2 targets");
        assertEquals(5, load("greatsword").maxTargets());
        assertTrue(sword.dash().isPresent() && sword.air().isPresent(), "dash and air attack");
        assertEquals(5, sword.moveset(true).combo().size(), "dual swords");
        assertEquals(5, load("dagger").moveset(true).combo().size(), "dual daggers");
        assertEquals(2, sword.moveset(true).combo().getFirst().phases().size(), "both blades hit (two phases)");
        assertTrue(load("greatsword").dual().isEmpty(), "no dual wielding of greatswords");
        assertEquals(HitShape.THRUST, load("fists").combo().getFirst().shape());
        for (String type : new String[]{"greatsword", "longsword", "dagger", "katana", "tachi", "spear", "trident"}) {
            assertTrue(load(type).combo().size() >= 2, type);
        }
    }

    @Test
    void attackSpeeds() throws Exception {
        assertEquals(1.0F, load("greatsword").attackSpeed(), "greatsword: slow");
        assertEquals(2.4F, load("dagger").attackSpeed(), "dagger: fast");
        WeaponType sword = load("sword");
        assertEquals(1.0F, sword.playSpeed(sword.combo().getFirst(), 1.6), 1.0E-6, "an iron sword plays at the speed");
        WeaponType greatsword = load("greatsword");
        assertEquals(1.6F, greatsword.playSpeed(greatsword.combo().getFirst(), 1.6), 1.0E-6,
                "a light item with the greatsword type plays faster");
        assertEquals(1.5F, sword.playSpeed(sword.dash().orElseThrow(), 2.4), 1.0E-6,
                "the sword dash scales fully with the attack speed");
        assertEquals(1.25F, sword.playSpeed(sword.air().orElseThrow(), 2.4), 1.0E-6, "air attacks scale half");
        assertEquals(10, sword.combo().getFirst().lengthTicks(1.0F), "recovery 0.5 s");
    }

    @Test
    void stancesMatchTheAttacks() throws Exception {
        // E2: the attacks end in these hold poses, so the stances use them too.
        Stance greatsword = load("greatsword").stance().orElseThrow();
        assertEquals("true_combat:combat_hold_twohand_heavy", greatsword.animation(Stance.Motion.IDLE).orElseThrow().toString());
        assertEquals("true_combat:combat_run_twohand_heavy", greatsword.animation(Stance.Motion.RUN).orElseThrow().toString());
        assertEquals("true_combat:combat_hold_onehand_medium", load("tachi").stance().orElseThrow().animation(Stance.Motion.IDLE)
                .orElseThrow().toString());
        assertEquals("true_combat:combat_hold_onehand_light", load("sword").stance().orElseThrow().animation(Stance.Motion.IDLE)
                .orElseThrow().toString(), "one-handed light weapons");
        assertTrue(load("trident").stance().isPresent(), "the trident holds like a polearm");
        assertTrue(load("fists").stance().isEmpty(), "the empty hand keeps the vanilla poses");
        Stance minimal = new Stance(Identifier.parse("x:idle"), Optional.empty(), Optional.empty(), Optional.empty());
        assertEquals(minimal.animation(Stance.Motion.IDLE), minimal.animation(Stance.Motion.RUN), "run falls back to idle");
        assertTrue(minimal.animation(Stance.Motion.SNEAK).isEmpty(), "no sneak animation: vanilla sneak pose");
    }

    @Test
    void everyReferencedAnimationExists() throws Exception {
        Set<String> animations = new HashSet<>();
        for (String file : new String[]{"classic_combat", "classic_stances", "combat_moves", "combat_stances", "combat_guard"}) {
            try (var in = WeaponTypeTest.class.getResourceAsStream("/assets/true_combat/player_animations/" + file + ".json")) {
                JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                        .getAsJsonObject("animations").keySet().forEach(name -> animations.add("true_combat:" + name));
            }
        }
        for (String type : new String[]{"sword", "fists", "greatsword", "longsword", "dagger", "katana", "tachi", "spear", "trident"}) {
            WeaponType weapon = load(type);
            for (boolean dual : new boolean[]{false, true}) {
                Moveset moveset = weapon.moveset(dual);
                java.util.List<WeaponAttack> attacks = new java.util.ArrayList<>(moveset.combo());
                moveset.dash().ifPresent(attacks::add);
                moveset.air().ifPresent(attacks::add);
                attacks.forEach(attack -> {
                    assertTrue(animations.contains(attack.animation().toString()), attack.animation().toString());
                    assertTrue(net.mavenmc.combat.attack.Swings.get(attack.animation()).isPresent(), "swing data " + attack.animation());
                    attack.phases().forEach(phase -> assertTrue(phase.from() <= phase.to() && phase.to() <= attack.recovery() + 0.3F,
                            "hit window inside the attack: " + attack.animation()));
                });
                moveset.guard().ifPresent(guard -> {
                    for (Identifier id : new Identifier[]{guard.animation(), guard.hit(), guard.breakAnimation()}) {
                        assertTrue(animations.contains(id.toString()), "guard " + id);
                    }
                });
                moveset.stance().ifPresent(stance -> {
                    for (Stance.Motion motion : Stance.Motion.values()) {
                        stance.animation(motion).ifPresent(id -> assertTrue(animations.contains(id.toString()), id.toString()));
                    }
                });
            }
            weapon.stance().ifPresent(stance -> {
                for (Stance.Motion motion : Stance.Motion.values()) {
                    stance.animation(motion).ifPresent(id -> assertTrue(animations.contains(id.toString()), id.toString()));
                }
            });
        }
    }

    @Test
    void swingSoundsPerType() throws Exception {
        assertEquals("true_combat:weapon.swing_heavy", load("greatsword").swingSound().toString());
        assertEquals("true_combat:weapon.swing_light", load("dagger").swingSound().toString());
        assertEquals("true_combat:weapon.swing_rod", load("spear").swingSound().toString());
        assertEquals(WeaponType.DEFAULT_SWING, load("sword").swingSound(), "medium whoosh by default");
        Set<String> sounds = new HashSet<>();
        try (var in = WeaponTypeTest.class.getResourceAsStream("/assets/true_combat/sounds.json")) {
            JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().keySet()
                    .forEach(name -> sounds.add("true_combat:" + name));
        }
        for (String type : new String[]{"sword", "fists", "greatsword", "longsword", "dagger", "katana", "tachi", "spear", "trident"}) {
            assertTrue(sounds.contains(load(type).swingSound().toString()), type + " swing sound defined");
        }
    }

    @Test
    void guardsFollowTheCombatSet() throws Exception {
        assertEquals("true_combat:combat_guard_sword_upper", load("sword").guard().orElseThrow().animation().toString());
        assertEquals("true_combat:combat_guard_longsword_upper", load("tachi").guard().orElseThrow().animation().toString());
        assertEquals("true_combat:combat_guard_break2", load("greatsword").guard().orElseThrow().breakAnimation().toString());
        assertTrue(load("spear").guard().isPresent(), "the spear can guard in the combat set");
        assertTrue(load("dagger").guard().isEmpty(), "no dagger guard");
        assertTrue(load("trident").guard().isEmpty(), "no trident guard");
    }

    @Test
    void optionalFieldsHaveDefaults() {
        var json = JsonParser.parseString("{\"combo\": [{\"animation\": \"x:y\"}]}");
        WeaponType type = WeaponType.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        WeaponAttack attack = type.combo().getFirst();
        assertEquals(3.0F, type.reach());
        assertEquals(0.5F, attack.recovery());
        assertEquals(HitShape.HORIZONTAL, attack.shape());
        assertEquals(1, type.maxTargets());
        assertEquals(1, attack.hitPhases().size(), "one default hit window");
        assertTrue(type.dash().isEmpty() && type.dual().isEmpty());
        assertTrue(!type.twoHanded());
        assertTrue(type.stance().isEmpty());
    }
}

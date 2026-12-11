package net.mavenmc.combat.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.client.AttackClient;
import net.mavenmc.combat.client.CombatAnimations;
import net.mavenmc.combat.client.DodgeAnimations;
import net.mavenmc.combat.client.DodgeClient;
import net.mavenmc.combat.client.StaminaHud;
import net.mavenmc.combat.client.StaminaClient;
import net.mavenmc.combat.client.TrueCombatClient;
import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client enters a singleplayer world, presses the roll key with simulated input and
 * checks that the player rolled about the configured distance and that the server took the charge.
 */
public final class TrueCombatClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_combat/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("effect give @a minecraft:saturation 60 10 true");
            context.waitTicks(20);

            if (context.computeOnClient(client -> DodgeClient.rules() == null)) {
                throw new AssertionError("the server did not send the dodge state on join");
            }
            // Third person, so the roll animation of the own player is drawn.
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(2);
            Vec3 start = context.computeOnClient(client -> client.player.position());
            context.getInput().pressKey(TrueCombatClient.ROLL_KEY);
            context.waitTicks(4);
            context.takeScreenshot("true_combat-roll-animation");
            context.waitTicks(16);
            if (context.computeOnClient(client -> DodgeAnimations.framesAnimated()) == 0) {
                throw new AssertionError("the roll animation was never drawn");
            }
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            Vec3 end = context.computeOnClient(client -> client.player.position());
            double distance = Math.hypot(end.x - start.x, end.z - start.z);
            LOGGER.info("[benchmark] Dodge roll distance {} blocks (configured 3)", String.format(java.util.Locale.ROOT, "%.2f", distance));
            context.takeScreenshot("true_combat-after-roll-cooldown-display");
            if (!context.computeOnClient(client -> StaminaHud.drawsItself() && StaminaHud.hasContent(client))) {
                throw new AssertionError("the stamina arrows must show while the stamina refills (without True HUD)");
            }

            if (context.computeOnClient(client -> DodgeClient.rollsStarted()) != 1) {
                throw new AssertionError("the roll key did not start a roll");
            }
            if (distance < 2.0 || distance > 4.5) {
                throw new AssertionError("roll distance " + distance + " is not about 3 blocks");
            }
            // A roll costs one arrow: 40 → 20 (refilled a little since).
            float stamina = context.computeOnClient(client -> StaminaClient.stamina());
            if (stamina > 30.0F) {
                throw new AssertionError("expected the roll to cost stamina, client shows " + stamina);
            }

            // Enchanted armor: Longfooted III (6 blocks); the stamina refills to two arrows (40 points) meanwhile.
            world.getServer().runCommand("item replace entity @a armor.feet with minecraft:iron_boots[minecraft:enchantments={\"true_combat:longfooted\":3}]");
            context.waitTicks(100);
            float rollDistance = context.computeOnClient(client -> DodgeClient.rules().distance());
            if (rollDistance != 6.0F) {
                throw new AssertionError("Longfooted not applied: " + rollDistance + " blocks");
            }
            Vec3 before = context.computeOnClient(client -> client.player.position());
            context.getInput().pressKey(TrueCombatClient.ROLL_KEY);
            context.waitTicks(15); // a new roll only when the previous one has finished
            context.getInput().pressKey(TrueCombatClient.ROLL_KEY);
            context.waitTicks(20);
            Vec3 after = context.computeOnClient(client -> client.player.position());
            int rolls = context.computeOnClient(client -> DodgeClient.rollsStarted());
            LOGGER.info("[benchmark] Enchanted double roll distance {} blocks (2 x 6 configured)",
                    String.format(java.util.Locale.ROOT, "%.2f", Math.hypot(after.x - before.x, after.z - before.z)));
            if (rolls != 3) {
                throw new AssertionError("two arrows: expected two more rolls, rolls started: " + rolls);
            }
            context.computeOnClient(client -> TrueCombat.managedConfig().save(TrueCombat.config()
                    .withCooldownDisplay(CombatConfig.CooldownDisplay.WHILE_RECHARGING)));
            context.waitTicks(200);
            if (context.computeOnClient(client -> StaminaHud.hasContent(client))) {
                throw new AssertionError("with \"while not full\" the stamina display must hide when it is full again");
            }
            benchmark(context);
            weaponCombo(context, world);
            weaponTrail(context, world);
            maceSmash(context, world);
            combatStance(context, world);
            cutThrough(context, world);
        }
    }

    /** Cost of the stamina wheel per frame (spec section 4: below 0.02 ms), shown with "always". */
    private static void benchmark(ClientGameTestContext context) {
        context.computeOnClient(client -> TrueCombat.managedConfig().save(TrueCombat.config()
                .withCooldownDisplay(CombatConfig.CooldownDisplay.ALWAYS)));
        context.waitTicks(5);
        context.runOnClient(client -> StaminaHud.startRecording(600));
        context.waitTicks(100);
        long[] nanos = context.computeOnClient(client -> StaminaHud.stopRecording());
        context.computeOnClient(client -> TrueCombat.managedConfig().save(TrueCombat.config()
                .withCooldownDisplay(CombatConfig.CooldownDisplay.WHILE_RECHARGING)));
        if (nanos.length < 20) {
            throw new AssertionError("too few frames recorded for the benchmark: " + nanos.length);
        }
        long[] sorted = nanos.clone();
        java.util.Arrays.sort(sorted);
        double median = sorted[sorted.length / 2] / 1_000_000.0;
        double p95 = sorted[(int) (sorted.length * 0.95)] / 1_000_000.0;
        LOGGER.info("[benchmark] True Combat cooldown display per frame: median {} ms, p95 {} ms ({} frames)",
                String.format(java.util.Locale.ROOT, "%.4f", median), String.format(java.util.Locale.ROOT, "%.4f", p95), sorted.length);
        if (median > 0.5) {
            throw new AssertionError("cooldown display takes too long per frame (guard 0.5 ms on shared CI): " + median + " ms");
        }
    }

    /** Phase C1: a real attack click with a sword starts a combo animation and the server hits the zombie in front. */
    private static void weaponCombo(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:iron_sword");
        world.getServer().runCommand("tp @a ~ ~ ~ 0 0");
        world.getServer().runCommand("execute at @a run summon minecraft:husk ~ ~ ~2.5 {NoAI:1b,PersistenceRequired:1b,Tags:[\"tc_target\"]}");
        context.waitTicks(20);
        int before = context.computeOnClient(client -> AttackClient.attacksStarted());
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(6);
        context.takeScreenshot("true_combat-sword-combo");
        context.waitTicks(10);
        int started = context.computeOnClient(client -> AttackClient.attacksStarted()) - before;
        int animations = context.computeOnClient(client -> CombatAnimations.played());
        float health = world.getServer().computeOnServer(server -> {
            for (var level : server.getAllLevels()) {
                for (var entity : level.getAllEntities()) {
                    if (entity.entityTags().contains("tc_target") && entity instanceof net.minecraft.world.entity.LivingEntity living) {
                        return living.getHealth();
                    }
                }
            }
            return -1.0F;
        });
        LOGGER.info("[client-gametest] True Combat combo: {} attack(s), {} animation(s), zombie health {}", started, animations, health);
        if (started != 1 || animations < 1) {
            throw new AssertionError("the attack click did not start a combo attack with animation");
        }
        if (health < 0 || health >= 20) {
            throw new AssertionError("the sword combo did not hit the zombie (health " + health + ")");
        }
    }

    /** Phase C6: a sword attack draws its weapon trail (third person, setting on by default). */
    private static void weaponTrail(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:iron_sword");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.waitTicks(30); // the combo of the previous test has ended
        int before = context.computeOnClient(client -> net.mavenmc.combat.client.WeaponTrails.piecesDrawn());
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(2);
        context.takeScreenshot("true_combat-weapon-trail");
        context.waitTicks(10);
        int pieces = context.computeOnClient(client -> net.mavenmc.combat.client.WeaponTrails.piecesDrawn()) - before;
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        LOGGER.info("[client-gametest] Weapon trail: {} trail pieces drawn", pieces);
        double trailMillis = context.computeOnClient(client -> net.mavenmc.combat.client.WeaponTrails.medianMillis());
        LOGGER.info("[benchmark] True Combat weapon trail per player and frame: median {} ms while a trail is shown",
                String.format(java.util.Locale.ROOT, "%.4f", trailMillis));
        if (pieces <= 0) {
            throw new AssertionError("the sword attack drew no weapon trail");
        }
    }

    /**
     * Mace (owner decision 2026-12-05): falling, the click is vanilla's smash attack (more damage than a normal hit);
     * on the ground the sword combos.
     */
    private static void maceSmash(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("kill @e[tag=tc_target]");
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:mace");
        context.waitTicks(40); // the previous attack has ended and the mace is fully charged, as a player would wait
        world.getServer().runCommand("execute at @a run summon minecraft:husk ~ ~ ~1 {NoAI:1b,PersistenceRequired:1b,Tags:[\"tc_target\"]}");
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~6 ~ 0 55");
        int before = context.computeOnClient(client -> AttackClient.attacksStarted());
        String state = "never in reach while falling";
        for (int tick = 0; tick < 40; tick++) {
            context.waitTicks(1);
            state = context.computeOnClient(client -> "fall=" + client.player.fallDistance + " onGround=" + client.player.onGround()
                    + " strength=" + client.player.getAttackStrengthScale(0.0F)
                    + " target=" + (client.hitResult == null ? "none" : client.hitResult.getType()));
            boolean ready = context.computeOnClient(client -> client.player.fallDistance > 2.0
                    && client.hitResult != null && client.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.ENTITY);
            if (ready) {
                context.getInput().pressKey(options -> options.keyAttack);
                break;
            }
        }
        context.waitTicks(10);
        int started = context.computeOnClient(client -> AttackClient.attacksStarted()) - before;
        float health = world.getServer().computeOnServer(server -> {
            for (var level : server.getAllLevels()) {
                for (var entity : level.getAllEntities()) {
                    if (entity.entityTags().contains("tc_target") && entity instanceof net.minecraft.world.entity.LivingEntity living) {
                        return living.getHealth();
                    }
                }
            }
            return -1.0F;
        });
        LOGGER.info("[client-gametest] Mace smash: {} ({} True Combat attacks), husk health {}", state, started, health);
        if (started != 0) {
            throw new AssertionError("falling with the mace must use vanilla's smash attack, not a combo: " + state);
        }
        // A normal mace hit deals 6; the smash adds 4 per fallen block for the first 3 blocks.
        if (health < 0 || health > 10) {
            throw new AssertionError("the mace smash did not deal its extra damage (husk health " + health + ", " + state + ")");
        }
        world.getServer().runCommand("kill @e[tag=tc_target]");
    }

    /**
     * Like Cut Through (owner decision 2026-12-10): with a weapon, a block without collision is swung through only
     * when an enemy stands behind it; otherwise it is mined as in vanilla (a sword cuts a cobweb).
     */
    private static void cutThrough(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("kill @e[tag=tc_target]");
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:iron_sword");
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
        world.getServer().runCommand("execute at @a run setblock ~ ~1 ~1 minecraft:cobweb");
        context.waitTicks(10);
        // No enemy behind the cobweb: holding the attack key cuts it.
        context.getInput().holdKeyFor(options -> options.keyAttack, 40);
        context.waitTicks(5);
        boolean cut = world.getServer().computeOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            return player.level().getBlockState(player.blockPosition().offset(0, 1, 1)).isAir();
        });
        if (!cut) {
            throw new AssertionError("a sword must cut a cobweb when no enemy stands behind it");
        }
        // An enemy behind the cobweb: the click attacks it and the cobweb stays.
        world.getServer().runCommand("execute at @a run setblock ~ ~1 ~1 minecraft:cobweb");
        world.getServer().runCommand("execute at @a run summon minecraft:husk ~ ~ ~2.5 {NoAI:1b,PersistenceRequired:1b,Tags:[\"tc_target\"]}");
        context.waitTicks(30);
        int before = context.computeOnClient(client -> AttackClient.attacksStarted());
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(20);
        int started = context.computeOnClient(client -> AttackClient.attacksStarted()) - before;
        boolean kept = world.getServer().computeOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            return player.level().getBlockState(player.blockPosition().offset(0, 1, 1)).is(net.minecraft.world.level.block.Blocks.COBWEB);
        });
        if (started != 1 || !kept) {
            throw new AssertionError("with an enemy behind the cobweb the sword must attack through it (attacks " + started
                    + ", cobweb kept " + kept + ")");
        }
        world.getServer().runCommand("kill @e[tag=tc_target]");
        world.getServer().runCommand("execute at @a run setblock ~ ~1 ~1 minecraft:air");
        itemFrame(context, world);
    }

    /** A left click on an item frame stays vanilla: the frame's item pops out (request of True Essentials, 2026-12-11). */
    private static void itemFrame(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("execute as @a at @s align xyz run tp @s ~0.5 ~ ~0.5 0 0");
        world.getServer().runCommand("execute at @a run setblock ~ ~1 ~2 minecraft:stone");
        world.getServer().runCommand("execute at @a align xyz run summon minecraft:item_frame ~0.5 ~1.5 ~1.97 {Facing:2b,Item:{id:\"minecraft:diamond\",count:1},Tags:[\"tc_frame\"]}");
        context.waitTicks(20);
        String aim = context.computeOnClient(client -> String.valueOf(client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                ? hit.getEntity() : client.hitResult == null ? null : client.hitResult.getType() + " " + client.hitResult.getLocation())
                + " player " + client.player.position() + " rot " + client.player.getYRot() + "/" + client.player.getXRot());
        LOGGER.info("[client-gametest] item frame aim: {}", aim);
        int before = context.computeOnClient(client -> AttackClient.attacksStarted());
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(10);
        int started = context.computeOnClient(client -> AttackClient.attacksStarted()) - before;
        boolean empty = world.getServer().computeOnServer(server -> {
            for (var level : server.getAllLevels()) {
                for (var entity : level.getAllEntities()) {
                    if (entity.entityTags().contains("tc_frame") && entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame) {
                        return frame.getItem().isEmpty();
                    }
                }
            }
            return false;
        });
        if (started != 0 || !empty) {
            throw new AssertionError("a left click on an item frame must stay vanilla (attacks " + started + ", item out " + empty + ")");
        }
        world.getServer().runCommand("kill @e[tag=tc_frame]");
        world.getServer().runCommand("kill @e[type=minecraft:item]");
        world.getServer().runCommand("execute at @a run setblock ~ ~1 ~2 minecraft:air");
    }

    /** Combat stance: a weapon with the greatsword type shows the greatsword idle stance. */
    private static void combatStance(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:iron_sword[true_combat:weapon={type:\"true_combat:greatsword\"}]");
        context.waitTicks(30);
        String stance = context.computeOnClient(client -> String.valueOf(net.mavenmc.combat.client.StanceAnimations.current(client.player)));
        context.takeScreenshot("true_combat-greatsword-stance");
        LOGGER.info("[client-gametest] True Combat stance: {}", stance);
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("bendable_cuboids")) {
            throw new AssertionError("Bendable Cuboids is not loaded: arms and legs would not bend");
        }
        if (!"true_combat:combat_hold_twohand_heavy".equals(stance)) {
            throw new AssertionError("holding a greatsword did not show the greatsword stance: " + stance);
        }
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:stick");
        context.waitTicks(10);
        if (context.computeOnClient(client -> net.mavenmc.combat.client.StanceAnimations.current(client.player)) != null) {
            throw new AssertionError("the stance did not end without a weapon");
        }
    }
}

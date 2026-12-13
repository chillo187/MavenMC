package net.mavenmc.combat.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.dodge.DodgeServer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * Server game tests for the dodge roll: the server side decides whether a roll counts (stamina, conditions,
 * invulnerability) and ignores invalid requests. The roll movement itself is client-side
 * and covered by the client game test.
 */
public final class TrueCombatGameTest {
    private static final CombatConfig DEFAULTS = CombatConfig.DEFAULTS;
    private static final CombatConfig STAMINA = CombatConfig.DEFAULTS;

    /** A survival player standing on the ground (mock players start with creative abilities). */
    private static ServerPlayer roller(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setOnGround(true);
        return player;
    }

    private static boolean roll(ServerPlayer player, CombatConfig config) {
        return DodgeServer.handleRoll(player, 0, 1, config);
    }

    /** A roller with full stamina (two arrows: 40 points). */
    private static ServerPlayer rested(GameTestHelper helper, CombatConfig config) {
        ServerPlayer player = roller(helper);
        DodgeServer.reset(player, config);
        net.mavenmc.combat.stamina.StaminaServer.reset(player, config);
        return player;
    }

    private static float stamina(ServerPlayer player) {
        return net.mavenmc.combat.stamina.StaminaServer.state(player, STAMINA).stamina();
    }

    @GameTest
    public void noRollInTheAir(GameTestHelper helper) {
        ServerPlayer player = rested(helper, DEFAULTS);
        player.setOnGround(false);
        helper.assertFalse(roll(player, DEFAULTS), "roll while jumping/falling");
        helper.assertValueEqual(stamina(player), 40.0F, "stamina kept");
        helper.succeed();
    }

    @GameTest
    public void noRollWhileUsingAnItem(GameTestHelper helper) {
        ServerPlayer player = rested(helper, DEFAULTS);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SHIELD));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        helper.assertTrue(player.isUsingItem(), "player blocks with the shield");
        helper.assertFalse(roll(player, DEFAULTS), "roll while blocking");
        helper.succeed();
    }

    @GameTest
    public void switchedOffFeatureRefusesRolls(GameTestHelper helper) {
        CombatConfig off = DEFAULTS.withDodgeEnabled(false);
        ServerPlayer player = rested(helper, off);
        helper.assertFalse(roll(player, off), "dodge roll switched off");
        helper.succeed();
    }

    @GameTest
    public void invalidDirectionsAreIgnored(GameTestHelper helper) {
        ServerPlayer player = rested(helper, DEFAULTS);
        helper.assertFalse(DodgeServer.handleRoll(player, Float.NaN, 1, DEFAULTS), "NaN");
        helper.assertFalse(DodgeServer.handleRoll(player, 30, 0, DEFAULTS), "too long");
        helper.assertFalse(DodgeServer.handleRoll(player, 0, 0, DEFAULTS), "zero");
        helper.assertValueEqual(stamina(player), 40.0F, "stamina kept");
        helper.succeed();
    }

    @GameTest
    public void invulnerabilityProtectsDuringTheRoll(GameTestHelper helper) {
        CombatConfig config = DEFAULTS.withInvulnerabilityTicks(10);
        ServerPlayer player = rested(helper, config);
        helper.assertFalse(DodgeServer.isInvulnerable(player), "not invulnerable before the roll");
        helper.assertTrue(roll(player, config), "roll must count");
        helper.assertTrue(DodgeServer.isInvulnerable(player), "invulnerable right after the roll");
        float health = player.getHealth();
        player.hurtServer(helper.getLevel(), player.damageSources().generic(), 4);
        helper.assertValueEqual(player.getHealth(), health, "no damage during the roll");
        helper.runAfterDelay(11, () -> {
            helper.assertFalse(DodgeServer.isInvulnerable(player), "window over");
            helper.succeed();
        });
    }

    @GameTest
    public void noInvulnerabilityByDefault(GameTestHelper helper) {
        ServerPlayer player = rested(helper, DEFAULTS);
        helper.assertTrue(roll(player, DEFAULTS), "roll must count");
        helper.assertFalse(DodgeServer.isInvulnerable(player), "default: no invulnerability");
        helper.succeed();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper, String name) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, name)));
    }

    private static ItemStack enchanted(GameTestHelper helper, net.minecraft.world.item.Item item, String name, int level) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(enchantment(helper, name), level);
        return stack;
    }

    @GameTest
    public void enchantmentsAreLoadedAndAvailableAtTheTable(GameTestHelper helper) {
        String[] names = {"acrobat", "longfooted", "stamina"};
        int[] maxLevels = {3, 3, 3};
        for (int i = 0; i < names.length; i++) {
            Holder<Enchantment> holder = enchantment(helper, names[i]);
            helper.assertValueEqual(holder.value().getMaxLevel(), maxLevels[i], names[i] + " max level");
            helper.assertTrue(holder.is(EnchantmentTags.IN_ENCHANTING_TABLE), names[i] + " in the enchanting table");
            helper.assertTrue(holder.is(EnchantmentTags.TRADEABLE), names[i] + " tradeable");
        }
        helper.assertTrue(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(
                Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "multi_dodge"))).isEmpty(),
                "Multi-Dodge is gone (owner decision 2026-12-08: rolls always cost the same)");
        helper.assertTrue(enchantment(helper, "acrobat").value().canEnchant(new ItemStack(Items.IRON_CHESTPLATE)), "Acrobat on chestplates");
        helper.assertTrue(enchantment(helper, "acrobat").value().canEnchant(new ItemStack(Items.IRON_LEGGINGS)), "Acrobat on leggings");
        helper.assertFalse(enchantment(helper, "acrobat").value().canEnchant(new ItemStack(Items.IRON_HELMET)), "Acrobat not on helmets");
        helper.assertTrue(enchantment(helper, "longfooted").value().canEnchant(new ItemStack(Items.IRON_BOOTS)), "Longfooted on boots");
        helper.assertTrue(enchantment(helper, "stamina").value().canEnchant(new ItemStack(Items.IRON_CHESTPLATE)), "Stamina on chestplates");
        helper.assertFalse(enchantment(helper, "stamina").value().canEnchant(new ItemStack(Items.IRON_LEGGINGS)), "Stamina only on chestplates");
        helper.succeed();
    }

    @GameTest
    public void enchantedArmorImprovesTheRoll(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, "acrobat", 3));
        player.setItemSlot(EquipmentSlot.LEGS, enchanted(helper, Items.IRON_LEGGINGS, "acrobat", 3));
        player.setItemSlot(EquipmentSlot.FEET, enchanted(helper, Items.IRON_BOOTS, "longfooted", 2));
        // Vanilla applies the enchantment attributes when the player's tick notices the equipment change. Mock players
        // are not ticked by a network connection, so run that player tick once by hand.
        player.doTick();
        helper.runAfterDelay(1, () -> {
            float regen = net.mavenmc.combat.stamina.StaminaAttributes.regen(player, DEFAULTS);
            helper.assertTrue(Math.abs(regen - 1.9F) < 1.0E-4F, "Acrobat III twice: +45 % +45 % stamina regeneration, was " + regen);
            helper.assertValueEqual(DodgeServer.distance(player, DEFAULTS), 5.0F, "Longfooted II: 3 + 2 blocks");
            helper.succeed();
        });
    }

    @GameTest
    public void staminaEnchantmentExtendsTheWheel(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, "stamina", 3));
        player.doTick();
        helper.runAfterDelay(1, () -> {
            helper.assertValueEqual(net.mavenmc.combat.stamina.StaminaAttributes.max(player, STAMINA), 55.0F,
                    "Stamina III: 40 + 15 points");
            helper.succeed();
        });
    }

    // ---- Weapon combos (combat system phase C1) ----

    @GameTest
    public void weaponTypesAreLoadedAndAssigned(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        helper.assertTrue(net.mavenmc.combat.weapon.WeaponTypes.of(access, new ItemStack(Items.DIAMOND_SWORD), true)
                .map(h -> h.key().identifier().getPath().equals("sword")).orElse(false), "diamond sword is a sword");
        helper.assertTrue(net.mavenmc.combat.weapon.WeaponTypes.of(access, new ItemStack(Items.IRON_AXE), true).isEmpty(),
                "an axe is a tool, not a weapon (owner decision 2026-12-05)");
        helper.assertTrue(net.mavenmc.combat.weapon.WeaponTypes.of(access, ItemStack.EMPTY, true)
                .map(h -> h.key().identifier().getPath().equals("fists")).orElse(false), "empty hand uses fists");
        helper.assertTrue(net.mavenmc.combat.weapon.WeaponTypes.of(access, new ItemStack(Items.STICK), true).isEmpty(),
                "a stick is no weapon");
        for (var spear : java.util.List.of(Items.WOODEN_SPEAR, Items.IRON_SPEAR, Items.NETHERITE_SPEAR)) {
            helper.assertTrue(net.mavenmc.combat.weapon.WeaponTypes.of(access, new ItemStack(spear), true)
                    .map(h -> h.key().identifier().getPath().equals("spear")).orElse(false), "vanilla spears are spears");
        }
        helper.assertTrue(net.mavenmc.combat.weapon.WeaponTypes.of(access, new ItemStack(Items.MACE), true)
                .map(h -> h.key().identifier().getPath().equals("sword")).orElse(false),
                "the mace uses the sword combos (owner decision 2026-12-05)");
        ItemStack component = new ItemStack(Items.STICK);
        component.set(net.mavenmc.combat.weapon.WeaponTypes.COMPONENT,
                new net.mavenmc.combat.weapon.WeaponComponent(Identifier.fromNamespaceAndPath("true_combat", "dagger")));
        helper.assertTrue(net.mavenmc.combat.weapon.WeaponTypes.of(access, component, true)
                .map(h -> h.key().identifier().getPath().equals("dagger")).orElse(false), "the item component wins");
        helper.succeed();
    }

    @GameTest
    public void swordComboHitsTheTargetsInFront(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        player.doTick(); // mock players are not ticked: applies the sword's attack speed (attack length depends on it)
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 2.0));
        player.snapTo(at.x, at.y, at.z, 0, 0); // looking south (+Z); left is +X
        // Husks: zombies would burn in daylight and lose health without a hit. Entity types are looked up by id (26.3 has no EntityType constants).
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        var left = helper.spawnWithNoFreeWill(type, 1.9F, 1, 3.5F);
        var right = helper.spawnWithNoFreeWill(type, 1.1F, 1, 3.5F);
        var behind = helper.spawnWithNoFreeWill(type, 1.5F, 1, 0.6F); // not at the structure's edge (suffocation)
        int hitsBefore = net.mavenmc.combat.attack.AttackServer.hitsDealt();
        helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                net.mavenmc.combat.weapon.Moveset.Kind.COMBO), 0, "first combo attack");
        helper.assertFalse(player.isSprinting(), "an attack stops the sprint");
        helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                net.mavenmc.combat.weapon.Moveset.Kind.COMBO), -1, "too early for the next");
        helper.runAfterDelay(8, () -> {
            // The slash sweeps through both husks in front (a sword hits up to 2 targets per swing).
            // (The global hit counter is not checked: game tests run side by side and attack too.)
            helper.assertTrue(net.mavenmc.combat.attack.AttackServer.hitsDealt() - hitsBefore >= 2, "hits dealt");
            helper.assertTrue(left.getHealth() < left.getMaxHealth() && right.getHealth() < right.getMaxHealth(), "both took damage");
            helper.assertValueEqual(behind.getHealth(), behind.getMaxHealth(), "husk behind untouched");
            helper.assertValueEqual(sword.getDamageValue(), 2, "one durability point per target hit");
            helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                    net.mavenmc.combat.weapon.Moveset.Kind.COMBO), 1, "combo continues");
            helper.succeed();
        });
    }

    /**
     * Dash attack at an aimed target close ahead while the server's view of the running player lags behind: the hit
     * boxes start where the client tapped, and the dash runs its full step past the target (owner report 2026-12-09:
     * sprint attacks often dealt no damage).
     */
    @GameTest(maxTicks = 40)
    public void dashAttackStartsWhereTheClientTapped(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        player.doTick();
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        var husk = helper.spawnWithNoFreeWill(type, 1.5F, 0, 4.6F); // 1.8 blocks ahead of the tap, on the floor
        // On the husk's level: the player does not fall in a game test (a dash swings high over a lower target).
        net.minecraft.world.phys.Vec3 lagging = new net.minecraft.world.phys.Vec3(husk.getX(), husk.getY(), husk.getZ() - 3.8);
        player.snapTo(lagging.x, lagging.y, lagging.z, 0, 0); // looking south (+Z)
        player.setSprinting(true);
        net.minecraft.world.phys.Vec3 tapped = lagging.add(0, 0, 2.0); // the client already ran 2 blocks further
        // (A dash attack returns the unchanged combo index: -1 before any combo attack.)
        net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                net.mavenmc.combat.weapon.Moveset.Kind.DASH, husk.getId(), tapped, 0.0F);
        helper.assertTrue(net.mavenmc.combat.attack.AttackServer.tickPlayer(player), "the dash attack runs");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the husk in front of the tap took damage");
            helper.succeed();
        });
    }

    /**
     * The greatsword's jump attack slams down in front of the player and hits a target 3 blocks ahead (owner report
     * 2026-12-09: it hit nothing beyond the block in front – its window ended before the blade came down).
     */
    @GameTest(maxTicks = 60)
    public void greatswordJumpAttackHitsAhead(GameTestHelper helper) {
        jumpAttack(helper, false);
    }

    /**
     * A jump attack right after jumping: the server still sees the player on the ground, the client already higher –
     * it is a jump attack all the same (owner report 2026-12-09: some jump attacks still did not connect).
     */
    @GameTest(maxTicks = 60)
    public void jumpAttackRightAfterJumpingCounts(GameTestHelper helper) {
        jumpAttack(helper, true);
    }

    private static void jumpAttack(GameTestHelper helper, boolean serverOnGround) {
        ServerPlayer player = roller(helper);
        ItemStack greatsword = new ItemStack(Items.IRON_SWORD);
        greatsword.set(net.mavenmc.combat.weapon.WeaponTypes.COMPONENT, new net.mavenmc.combat.weapon.WeaponComponent(
                Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "greatsword")));
        player.setItemSlot(EquipmentSlot.MAINHAND, greatsword);
        player.doTick();
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        var husk = helper.spawnWithNoFreeWill(type, 1.5F, 0, 3.8F);
        player.snapTo(husk.getX(), husk.getY(), husk.getZ() - 3.0, 0, 0); // on the husk's level, looking south (+Z)
        player.setOnGround(serverOnGround);
        net.minecraft.world.phys.Vec3 tapped = player.position().add(0, serverOnGround ? 0.4 : 0.0, 0);
        net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS, net.mavenmc.combat.weapon.Moveset.Kind.AIR, -1,
                tapped, 0.0F);
        helper.assertTrue(net.mavenmc.combat.attack.AttackServer.tickPlayer(player), "the jump attack runs");
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the husk 3 blocks ahead took damage");
            helper.succeed();
        });
    }

    /**
     * A target right in front of the player is hit although the attack's step (the expected position) would lead past
     * it: the blade is also checked where the player really stands.
     */
    @GameTest
    public void swordHitsATargetAtPointBlank(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        player.doTick();
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5));
        player.snapTo(at.x, at.y, at.z, 0, 0);
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        var husk = helper.spawnWithNoFreeWill(type, 1.5F, 1, 2.2F); // 0.7 blocks ahead: the boxes touch
        helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                net.mavenmc.combat.weapon.Moveset.Kind.COMBO), 0, "attack");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the husk at point blank took damage");
            helper.succeed();
        });
    }

    /** Hit stun: a hit stops a mob for a moment, longer with more impact (greatsword ~0.5 s). */
    @GameTest
    public void hitStunsTheMob(GameTestHelper helper) {
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        var husk = helper.spawnWithNoFreeWill(type, 1.5F, 1, 1.5F);
        float seconds = net.mavenmc.combat.attack.StunServer.hit(husk, 3.6F);
        helper.assertTrue(seconds > 0.5F && seconds < 0.52F, "greatsword stun 0.51 s, was " + seconds);
        helper.assertTrue(net.mavenmc.combat.attack.StunServer.isStunned(husk), "stunned right after the hit");
        helper.runAfterDelay(12, () -> {
            helper.assertFalse(net.mavenmc.combat.attack.StunServer.isStunned(husk), "the stun is over");
            helper.succeed();
        });
    }

    /**
     * Cost of the hit detection (PERFORMANCE_STANDARDS, combat plan section 5: below 0.05 ms per attacking player per
     * server tick): one tick of a sword swing swept against four husks nearby, measured many times.
     */
    @GameTest
    public void hitDetectionCost(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5));
        player.snapTo(at.x, at.y, at.z, 0, 0);
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        helper.spawnWithNoFreeWill(type, 0.8F, 1, 2.8F);
        helper.spawnWithNoFreeWill(type, 2.2F, 1, 2.8F);
        helper.spawnWithNoFreeWill(type, 1.5F, 1, 3.4F);
        helper.spawnWithNoFreeWill(type, 1.5F, 1, 0.6F);
        var weapon = net.mavenmc.combat.weapon.WeaponTypes.of(helper.getLevel().registryAccess(), player.getMainHandItem(), true)
                .orElseThrow().value();
        var attack = weapon.combo().get(0);
        var swing = net.mavenmc.combat.attack.Swings.get(attack.animation()).orElseThrow();
        var phase = attack.phases().get(0);
        var collider = phase.collider().orElse(weapon.collider());
        net.minecraft.world.phys.Vec3 origin = player.position();
        int runs = 2000;
        long[] nanos = new long[runs];
        int found = 0;
        for (int i = 0; i < runs; i++) {
            float from = phase.from() + (i % 4) * 0.05F; // one tick of the hit window
            long start = System.nanoTime();
            found += net.mavenmc.combat.attack.AttackTargets.sweep(player, t -> origin, swing, phase, collider, from,
                    Math.min(from + 0.05F, phase.to()), 1.0F, new java.util.HashSet<>()).size();
            nanos[i] = System.nanoTime() - start;
        }
        java.util.Arrays.sort(nanos);
        double median = nanos[runs / 2] / 1_000_000.0;
        double p95 = nanos[(int) (runs * 0.95)] / 1_000_000.0;
        net.mavenmc.combat.TrueCombat.LOGGER.info("[benchmark] True Combat hit detection per attacking player and tick: median {} ms, p95 {} ms ({} runs, {} targets found)",
                String.format(java.util.Locale.ROOT, "%.4f", median), String.format(java.util.Locale.ROOT, "%.4f", p95), runs, found);
        helper.assertTrue(found > 0, "the swing found targets");
        // Guard for shared CI runners (target 0.05 ms, measured value in the log).
        helper.assertTrue(median < 0.5, "hit detection too slow: " + median + " ms");
        helper.succeed();
    }

    @GameTest
    public void twoSwordsAreDualWielded(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        var access = helper.getLevel().registryAccess();
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        var single = net.mavenmc.combat.weapon.WeaponTypes.wielding(access, player, false).orElseThrow();
        helper.assertFalse(single.dual(), "one sword");
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.STONE_SWORD));
        var dual = net.mavenmc.combat.weapon.WeaponTypes.wielding(access, player, false).orElseThrow();
        helper.assertTrue(dual.dual(), "two swords");
        helper.assertValueEqual(dual.moveset().combo().getFirst().animation().getPath(), "combat_sword_dual_auto1", "dual moveset");
        helper.assertTrue(dual.moveset().combo().get(1).phases().stream()
                        .anyMatch(phase -> phase.hand() == net.mavenmc.combat.weapon.AttackPhase.Hand.OFF),
                "the second dual attack also strikes with the off hand");
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        helper.assertFalse(net.mavenmc.combat.weapon.WeaponTypes.wielding(access, player, false).orElseThrow().dual(),
                "sword and shield");
        helper.succeed();
    }

    @GameTest
    public void dashAttackNeedsASprint(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        player.doTick();
        player.setSprinting(false);
        helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                net.mavenmc.combat.weapon.Moveset.Kind.DASH), 0, "without a sprint: a normal combo attack");
        helper.runAfterDelay(20, () -> {
            player.setSprinting(true);
            helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                    net.mavenmc.combat.weapon.Moveset.Kind.DASH), 0, "dash attack: the combo position stays");
            helper.assertFalse(player.isSprinting(), "the dash attack ends the sprint");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void rollsCostOneArrowOfStamina(GameTestHelper helper) {
        ServerPlayer player = rested(helper, STAMINA);
        // 40 stamina, 20 per roll: two rolls; a roll needs its full cost and waits for the previous one to finish.
        helper.assertTrue(roll(player, STAMINA), "first roll");
        helper.assertValueEqual(stamina(player), 20.0F, "a roll costs 20");
        helper.assertFalse(roll(player, STAMINA), "no second roll while the first runs");
        helper.runAfterDelay(net.mavenmc.combat.dodge.DodgeMath.MIN_TICKS_BETWEEN_ROLLS, () -> {
            helper.assertTrue(roll(player, STAMINA), "second roll when the first has finished");
            helper.assertTrue(net.mavenmc.combat.stamina.StaminaServer.state(player, STAMINA).exhausted(), "empty: exhausted");
            helper.runAfterDelay(net.mavenmc.combat.dodge.DodgeMath.MIN_TICKS_BETWEEN_ROLLS, () -> {
                helper.assertFalse(roll(player, STAMINA), "third roll: no stamina left");
                helper.succeed();
            });
        });
    }

    @GameTest
    public void heavyArmorDoesNotChangeTheRollCost(GameTestHelper helper) {
        ServerPlayer player = rested(helper, STAMINA);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        player.doTick();
        helper.assertTrue(roll(player, STAMINA), "roll in full diamond armor");
        helper.assertValueEqual(stamina(player), 20.0F, "still 20 per roll (owner decision 2026-12-08)");
        helper.succeed();
    }

    @GameTest
    public void guardBlocksHitsFromTheFront(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 2.0));
        player.snapTo(at.x, at.y, at.z, 0, 0); // looking south (+Z)
        net.mavenmc.combat.stamina.StaminaServer.reset(player, STAMINA);
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        var front = helper.spawnWithNoFreeWill(type, 1.5F, 1, 3.5F);
        var behind = helper.spawnWithNoFreeWill(type, 1.5F, 1, 0.6F);
        net.mavenmc.combat.guard.GuardServer.handleGuard(player, STAMINA, true);
        helper.assertTrue(net.mavenmc.combat.guard.GuardServer.isGuarding(player), "guard up");
        var level = helper.getLevel();
        // The damage hook is tested directly (mock players have spawn protection against real damage).
        helper.assertTrue(net.mavenmc.combat.guard.GuardServer.tryBlock(player, level.damageSources().mobAttack(front), STAMINA),
                "hit from the front blocked");
        helper.assertValueEqual(stamina(player), 30.0F, "a blocked hit costs 10 points");
        helper.assertFalse(net.mavenmc.combat.guard.GuardServer.tryBlock(player, level.damageSources().mobAttack(behind), STAMINA),
                "hit from behind not blocked");
        helper.assertFalse(net.mavenmc.combat.guard.GuardServer.tryBlock(player, level.damageSources().generic(), STAMINA),
                "damage without an attacker not blocked");
        // 10 per hit, always the same: three more blocks, then the guard breaks.
        for (int hit = 0; hit < 4 && net.mavenmc.combat.guard.GuardServer.isGuarding(player); hit++) {
            helper.assertTrue(net.mavenmc.combat.guard.GuardServer.tryBlock(player, level.damageSources().mobAttack(front), STAMINA),
                    "blocked (also the breaking hit does no damage)");
        }
        helper.assertFalse(net.mavenmc.combat.guard.GuardServer.isGuarding(player), "the guard broke");
        helper.assertTrue(net.mavenmc.combat.guard.GuardServer.isStunned(player), "stunned after the guard break");
        helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, STAMINA,
                net.mavenmc.combat.weapon.Moveset.Kind.COMBO), -1, "no attack while stunned");
        helper.succeed();
    }

    @GameTest
    public void daggersCannotGuard(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        ItemStack dagger = new ItemStack(Items.STICK);
        dagger.set(net.mavenmc.combat.weapon.WeaponTypes.COMPONENT,
                new net.mavenmc.combat.weapon.WeaponComponent(Identifier.fromNamespaceAndPath("true_combat", "dagger")));
        player.setItemSlot(EquipmentSlot.MAINHAND, dagger);
        net.mavenmc.combat.guard.GuardServer.handleGuard(player, STAMINA, true);
        helper.assertFalse(net.mavenmc.combat.guard.GuardServer.isGuarding(player), "no guard with a dagger");
        helper.succeed();
    }

    @GameTest
    public void weaponsAreSheathedAndDrawn(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.getInventory().setSelectedSlot(0);
        player.getInventory().setItem(0, sword);
        net.mavenmc.combat.attack.SheathServer.toggle(player, STAMINA);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the hand is empty after sheathing");
        helper.assertTrue(net.mavenmc.combat.attack.SheathServer.sheathed(player).main() == sword, "the sword is on the body");
        // A torch in the hand: drawing uses a free hotbar slot and selects it.
        player.getInventory().setItem(0, new ItemStack(Items.TORCH));
        net.mavenmc.combat.attack.SheathServer.toggle(player, STAMINA);
        helper.assertValueEqual(player.getInventory().getSelectedSlot(), 1, "drawn into the next free slot");
        helper.assertTrue(player.getMainHandItem() == sword, "the sword is back in the hand");
        helper.assertTrue(net.mavenmc.combat.attack.SheathServer.sheathed(player).isEmpty(), "the weapon slot is empty");
        helper.assertTrue(player.getInventory().getItem(0).is(Items.TORCH), "the torch stays");
        helper.succeed();
    }

    /** Death with a sheathed weapon (True Weapons request 2026-12-06): drops, totem and keepInventory. */
    @GameTest
    public void sheathedWeaponsOnDeath(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        net.minecraft.world.damagesource.DamageSource fall = player.damageSources().fall();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.getInventory().setSelectedSlot(0);
        player.getInventory().setItem(0, sword);
        net.mavenmc.combat.attack.SheathServer.toggle(player, STAMINA);
        // keepInventory: the weapon stays on the body (it is kept through the respawn).
        net.mavenmc.combat.attack.SheathServer.beforeDeath(player, fall, true);
        helper.assertTrue(net.mavenmc.combat.attack.SheathServer.sheathed(player).main() == sword, "kept on the body");
        // A totem in the off hand saves the player: nothing is unsheathed.
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        net.mavenmc.combat.attack.SheathServer.beforeDeath(player, fall, false);
        helper.assertTrue(net.mavenmc.combat.attack.SheathServer.sheathed(player).main() == sword, "the totem saves: still sheathed");
        // Real death: the weapon goes back into the inventory and drops with it.
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        net.mavenmc.combat.attack.SheathServer.beforeDeath(player, fall, false);
        helper.assertTrue(net.mavenmc.combat.attack.SheathServer.sheathed(player).isEmpty(), "no longer sheathed");
        helper.assertTrue(player.getInventory().contains(stack -> stack.is(Items.IRON_SWORD)), "the sword is in the inventory and drops with it");
        helper.succeed();
    }

    /** Bows and crossbows can be sheathed onto the back too (owner request 2026-12-06); other items cannot. */
    @GameTest
    public void rangedWeaponsAreSheathed(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.getInventory().setSelectedSlot(0);
        for (var item : java.util.List.of(Items.BOW, Items.CROSSBOW)) {
            ItemStack ranged = new ItemStack(item);
            player.getInventory().setItem(0, ranged);
            net.mavenmc.combat.attack.SheathServer.toggle(player, STAMINA);
            helper.assertTrue(net.mavenmc.combat.attack.SheathServer.sheathed(player).main() == ranged, item + " is on the back");
            net.mavenmc.combat.attack.SheathServer.toggle(player, STAMINA);
            helper.assertTrue(player.getMainHandItem() == ranged, item + " is drawn again");
        }
        ItemStack torch = new ItemStack(Items.TORCH);
        player.getInventory().setItem(0, torch);
        net.mavenmc.combat.attack.SheathServer.toggle(player, STAMINA);
        helper.assertTrue(player.getMainHandItem() == torch, "a torch is not sheathed");
        helper.succeed();
    }

    @GameTest
    public void combosCanBeSwitchedOff(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS.withWeaponMovesets(false),
                net.mavenmc.combat.weapon.Moveset.Kind.COMBO), -1,
                "feature off");
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
        helper.assertValueEqual(net.mavenmc.combat.attack.AttackServer.handleAttack(player, DEFAULTS,
                net.mavenmc.combat.weapon.Moveset.Kind.COMBO), -1, "no weapon");
        helper.succeed();
    }

    @GameTest
    public void testKitGivesEveryWeaponType(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        player.getInventory().clearContent();
        int given = net.mavenmc.combat.command.CombatCommands.testKit(player);
        var access = helper.getLevel().registryAccess();
        java.util.Set<String> types = new java.util.HashSet<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            var stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue; // an empty slot counts as fists
            }
            net.mavenmc.combat.weapon.WeaponTypes.of(access, stack, false)
                    .ifPresent(holder -> types.add(holder.key().identifier().getPath()));
        }
        helper.assertValueEqual(types.size(), given, "one test weapon per weapon type");
        helper.assertTrue(types.containsAll(java.util.List.of("greatsword", "longsword", "katana", "tachi", "dagger", "spear")),
                "heavy and special weapon types are in the kit");
        helper.succeed();
    }

    /** Experiment: arrows at partial draw against a husk close ahead. */
    @GameTest(maxTicks = 400)
    public void zzArrowExperiment(GameTestHelper helper) {
        ServerPlayer player = roller(helper);
        @SuppressWarnings("unchecked")
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries
                .ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        var husk = helper.spawnWithNoFreeWill(type, 1.5F, 0, 5.5F);
        husk.setHealth(1000);
        player.snapTo(husk.getX(), husk.getY(), husk.getZ() - 4.0, 0, 0);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        int[] draws = {3, 5, 8, 12, 20, 3, 5, 8};
        int[] step = {0};
        float[] last = {husk.getHealth()};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < draws.length; i++) {
            int index = i;
            helper.runAfterDelay(5 + i * 40, () -> {
                ItemStack bow = player.getMainHandItem();
                player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                bow.getItem().releaseUsing(bow, helper.getLevel(), player, bow.getUseDuration(player) - draws[index]);
                player.stopUsingItem();
            });
            helper.runAfterDelay(5 + i * 40 + 35, () -> {
                float h = husk.getHealth();
                out.append(" draw").append(draws[index]).append(":").append(last[0] - h);
                last[0] = h;
            });
        }
        helper.runAfterDelay(5 + draws.length * 40, () -> {
            org.slf4j.LoggerFactory.getLogger("arrowexp").info("ARROWEXP damage per shot:{}", out);
            helper.succeed();
        });
    }
}

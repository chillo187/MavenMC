package net.mavenmc.enchanting.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.effect.Beheading;
import net.mavenmc.enchanting.effect.Quickdraw;
import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Server game tests for the new enchantments (spec 3.5, E6). */
public final class NewEnchantmentsGameTest {
    private static final BlockPos MOB = new BlockPos(2, 2, 2);

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static Holder<Enchantment> ours(GameTestHelper helper, String name) {
        return enchantment(helper, ResourceKey.create(Registries.ENCHANTMENT, TrueEnchanting.id(name)));
    }

    private static ItemStack enchanted(GameTestHelper helper, net.minecraft.world.item.Item item, String name, int level) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(ours(helper, name), level);
        return stack;
    }

    private static float damage(GameTestHelper helper, ItemStack weapon, LivingEntity target, DamageSource source) {
        return EnchantmentHelper.modifyDamage(helper.getLevel(), weapon, target, source, 5.0f);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // Survival: mobs never target creative players.
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 4.5)));
        return player;
    }

    private static AbstractArrow arrow(GameTestHelper helper, ServerPlayer shooter) {
        AbstractArrow arrow = EntityTypes.ARROW.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        check(arrow != null, "no arrow");
        arrow.setOwner(shooter);
        return arrow;
    }

    @GameTest
    public void allNineEnchantmentsAreLoaded(GameTestHelper helper) {
        for (String name : new String[] {"illagers_bane", "frostbite", "executioner", "ambush", "beheading", "frostshot",
                "quickdraw", "longshot", "steady_aim"}) {
            Holder<Enchantment> holder = ours(helper, name);
            check(holder.is(net.minecraft.tags.EnchantmentTags.IN_ENCHANTING_TABLE), name + " is not offered by the table");
        }
        helper.succeed();
    }

    @GameTest
    public void illagersBaneHitsIllagersOnly(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = enchanted(helper, Items.IRON_SWORD, "illagers_bane", 5);
        DamageSource source = helper.getLevel().damageSources().playerAttack(player);
        float vindicator = damage(helper, sword, helper.spawn(EntityTypes.VINDICATOR, MOB), source);
        float zombie = damage(helper, sword, helper.spawn(EntityTypes.ZOMBIE, MOB), source);
        check(vindicator == 17.5f, "Illager's Bane V against a vindicator: " + vindicator);
        check(zombie == 5.0f, "no bonus against a zombie: " + zombie);
        check(!EnchantmentHelper.isEnchantmentCompatible(java.util.List.of(enchantment(helper, Enchantments.SHARPNESS)), ours(helper, "illagers_bane")),
                "Illager's Bane must not combine with Sharpness");
        helper.succeed();
    }

    @GameTest
    public void frostbiteFreezesAndSlows(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        ItemStack sword = enchanted(helper, Items.IRON_SWORD, "frostbite", 2);
        EnchantmentHelper.doPostAttackEffectsWithItemSource(helper.getLevel(), zombie, helper.getLevel().damageSources().playerAttack(player), sword);
        check(zombie.getTicksFrozen() == 120, "Frostbite II should freeze for 120 ticks: " + zombie.getTicksFrozen());
        check(zombie.hasEffect(MobEffects.SLOWNESS), "Frostbite should slow");
        EnchantmentHelper.doPostAttackEffectsWithItemSource(helper.getLevel(), zombie, helper.getLevel().damageSources().playerAttack(player), sword);
        check(zombie.getTicksFrozen() == zombie.getTicksRequiredToFreeze(), "freezing stops at fully frozen: " + zombie.getTicksFrozen());
        check(!EnchantmentHelper.isEnchantmentCompatible(java.util.List.of(enchantment(helper, Enchantments.FIRE_ASPECT)), ours(helper, "frostbite")),
                "Frostbite must not combine with Fire Aspect");
        helper.succeed();
    }

    @GameTest
    public void executionerOnlyAgainstWoundedTargets(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        ItemStack sword = enchanted(helper, Items.IRON_SWORD, "executioner", 3);
        DamageSource source = helper.getLevel().damageSources().playerAttack(player);
        check(damage(helper, sword, zombie, source) == 5.0f, "no bonus at full health");
        zombie.setHealth(zombie.getMaxHealth() * 0.2f);
        float wounded = damage(helper, sword, zombie, source);
        check(wounded == 8.0f, "Executioner III below 30 %: " + wounded);
        helper.succeed();
    }

    @GameTest
    public void ambushOnlyAgainstUnawareMobs(GameTestHelper helper) {
        // Attacker is a mob: test players can be untargetable (difficulty), the rule is the same for players.
        Mob attacker = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(4, 2, 4));
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        ItemStack sword = enchanted(helper, Items.IRON_SWORD, "ambush", 1);
        DamageSource source = helper.getLevel().damageSources().mobAttack(attacker);
        float unaware = damage(helper, sword, zombie, source);
        check(Math.abs(unaware - 6.0f) < 0.001f, "Ambush I against an unaware mob: " + unaware);
        zombie.setTarget(attacker);
        check(zombie.getTarget() == attacker, "test setup: the zombie should target the attacker");
        check(damage(helper, sword, zombie, source) == 5.0f, "no bonus when the mob is after the attacker");
        helper.succeed();
    }

    @GameTest
    public void beheadingRollsTheRightHead(GameTestHelper helper) {
        // Find a seed whose first roll succeeds at 9 % (Beheading III), so the test is not random.
        long seed = 0;
        while (RandomSource.create(seed).nextFloat() >= 0.09f) {
            seed++;
        }
        check(Beheading.rollHead(EntityTypes.ZOMBIE, 3, RandomSource.create(seed)).is(Items.ZOMBIE_HEAD), "zombie head expected");
        check(Beheading.rollHead(EntityTypes.WITHER_SKELETON, 3, RandomSource.create(seed)).is(Items.WITHER_SKELETON_SKULL), "wither skull expected");
        check(Beheading.rollHead(EntityTypes.ZOMBIE, 0, RandomSource.create(seed)).isEmpty(), "no head without Beheading");
        check(Beheading.rollHead(EntityTypes.COW, 3, RandomSource.create(seed)).isEmpty(), "cows have no head item");
        ItemStack axe = enchanted(helper, Items.IRON_AXE, "beheading", 2);
        check(TrueEnchantments.level(helper.getLevel().registryAccess(), TrueEnchantments.BEHEADING, axe) == 2, "level lookup");
        helper.succeed();
    }

    @GameTest
    public void frostshotArrowsFreeze(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        ItemStack bow = enchanted(helper, Items.BOW, "frostshot", 1);
        DamageSource source = helper.getLevel().damageSources().arrow(arrow(helper, player), player);
        EnchantmentHelper.doPostAttackEffectsWithItemSource(helper.getLevel(), zombie, source, bow);
        check(zombie.getTicksFrozen() == 60, "Frostshot I should freeze for 60 ticks: " + zombie.getTicksFrozen());
        check(zombie.hasEffect(MobEffects.SLOWNESS), "Frostshot should slow");
        check(!EnchantmentHelper.isEnchantmentCompatible(java.util.List.of(enchantment(helper, Enchantments.FLAME)), ours(helper, "frostshot")),
                "Frostshot must not combine with Flame");
        helper.succeed();
    }

    @GameTest
    public void quickdrawCountsDrawingFaster(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack bow = enchanted(helper, Items.BOW, "quickdraw", 2);
        check(Quickdraw.ticks(player, bow, 10) == 13, "Quickdraw II: 10 ticks count as 13, got " + Quickdraw.ticks(player, bow, 10));
        check(Quickdraw.ticks(player, new ItemStack(Items.BOW), 10) == 10, "plain bow unchanged");
        helper.succeed();
    }

    @GameTest
    public void longshotGrowsWithDistanceAndIsCapped(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        ItemStack bow = enchanted(helper, Items.BOW, "longshot", 2);
        DamageSource source = helper.getLevel().damageSources().arrow(arrow(helper, player), player);
        check(damage(helper, bow, zombie, source) == 5.0f, "no bonus up close");
        player.setPos(zombie.getX() + 20, zombie.getY(), zombie.getZ());
        check(damage(helper, bow, zombie, source) == 6.0f, "Longshot II at 20 blocks: " + damage(helper, bow, zombie, source));
        player.setPos(zombie.getX() + 60, zombie.getY(), zombie.getZ());
        check(damage(helper, bow, zombie, source) == 7.0f, "Longshot II at 60 blocks (capped): " + damage(helper, bow, zombie, source));
        helper.succeed();
    }

    @GameTest
    public void steadyAimNarrowsMultishot(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ServerLevel level = helper.getLevel();
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(enchantment(helper, Enchantments.MULTISHOT), 1);
        float vanilla = EnchantmentHelper.processProjectileSpread(level, crossbow, player, 0.0f);
        crossbow.enchant(ours(helper, "steady_aim"), 3);
        float steady = EnchantmentHelper.processProjectileSpread(level, crossbow, player, 0.0f);
        check(vanilla == 10.0f, "vanilla Multishot spread: " + vanilla);
        check(steady == 2.5f, "Steady Aim III spread: " + steady);
        helper.succeed();
    }
}

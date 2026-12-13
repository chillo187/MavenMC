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

    // ---- E7 ----

    @GameTest
    public void e7EnchantmentsAreLoadedAndCursesStayOutOfTheTable(GameTestHelper helper) {
        for (String name : new String[] {"replenish", "auto_smelt", "vein_miner", "steadfast", "cushioning", "featherstep",
                "silk_step", "last_stand", "smartstop", "glider", "counterguard"}) {
            check(ours(helper, name).is(net.minecraft.tags.EnchantmentTags.IN_ENCHANTING_TABLE), name + " is not offered by the table");
        }
        for (String curse : new String[] {"fragility_curse", "irreparability_curse"}) {
            check(ours(helper, curse).is(net.minecraft.tags.EnchantmentTags.CURSE), curse + " is not a curse");
            check(!ours(helper, curse).is(net.minecraft.tags.EnchantmentTags.IN_ENCHANTING_TABLE), curse + " must not be in the table");
        }
        check(!EnchantmentHelper.isEnchantmentCompatible(java.util.List.of(enchantment(helper, Enchantments.SILK_TOUCH)), ours(helper, "auto_smelt")),
                "Auto Smelt must not combine with Silk Touch");
        check(!EnchantmentHelper.isEnchantmentCompatible(java.util.List.of(enchantment(helper, Enchantments.MENDING)), ours(helper, "irreparability_curse")),
                "Curse of Irreparability must not combine with Mending");
        helper.succeed();
    }

    @GameTest
    public void replenishReplantsWithASeedFromTheInventory(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, enchanted(helper, Items.IRON_HOE, "replenish", 1));
        player.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 2));
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState());
        var wheat = (net.minecraft.world.level.block.CropBlock) net.minecraft.world.level.block.Blocks.WHEAT;
        net.mavenmc.enchanting.effect.Replenish.afterBreak(helper.getLevel(), player, pos, wheat.getStateForAge(wheat.getMaxAge()));
        check(helper.getLevel().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.WHEAT), "wheat not replanted");
        check(player.getInventory().countItem(Items.WHEAT_SEEDS) == 1, "one seed should be used");
        helper.getLevel().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        net.mavenmc.enchanting.effect.Replenish.afterBreak(helper.getLevel(), player, pos, wheat.getStateForAge(3));
        check(helper.getLevel().getBlockState(pos).isAir(), "unripe wheat is not replanted");
        helper.succeed();
    }

    @GameTest
    public void autoSmeltUsesFurnaceRecipes(GameTestHelper helper) {
        ItemStack ingots = net.mavenmc.enchanting.effect.AutoSmelt.smelted(helper.getLevel(), new ItemStack(Items.RAW_IRON, 3));
        check(ingots.is(Items.IRON_INGOT) && ingots.getCount() == 3, "raw iron should smelt to 3 ingots: " + ingots);
        check(net.mavenmc.enchanting.effect.AutoSmelt.smelted(helper.getLevel(), new ItemStack(Items.IRON_INGOT)).is(Items.IRON_INGOT),
                "ingots are not smelted again");
        helper.succeed();
    }

    @GameTest
    public void veinMinerFindsConnectedOresUpToTheLimit(GameTestHelper helper) {
        BlockPos start = helper.absolutePos(new BlockPos(0, 2, 1));
        for (int x = 0; x < 7; x++) {
            helper.getLevel().setBlockAndUpdate(start.east(x), net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState());
        }
        var found = net.mavenmc.enchanting.effect.VeinMiner.connected(helper.getLevel(), start, net.minecraft.world.level.block.Blocks.IRON_ORE, 4);
        check(found.size() == 4, "Vein Miner I takes 4 more ores, found " + found.size());
        check(!found.contains(start), "the first ore is not counted twice");
        helper.succeed();
    }

    @GameTest
    public void steadfastAddsKnockbackResistance(GameTestHelper helper) {
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, enchanted(helper, Items.IRON_LEGGINGS, "steadfast", 3));
        helper.runAfterDelay(3, () -> {
            double value = zombie.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            check(Math.abs(value - 0.3) < 0.001, "Steadfast III knockback resistance: " + value);
            helper.succeed();
        });
    }

    @GameTest
    public void cushioningProtectsFromWalls(GameTestHelper helper) {
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, "cushioning", 3));
        ServerLevel level = helper.getLevel();
        check(EnchantmentHelper.getDamageProtection(level, zombie, level.damageSources().flyIntoWall()) == 9.0f, "Cushioning III against walls");
        check(EnchantmentHelper.getDamageProtection(level, zombie, level.damageSources().generic()) == 0.0f, "no protection from other damage");
        helper.succeed();
    }

    @GameTest
    public void silkStepKeepsFarmland(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var farmland = net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState();
        helper.getLevel().setBlockAndUpdate(pos, farmland);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, enchanted(helper, Items.IRON_BOOTS, "silk_step", 1));
        farmland.getBlock().fallOn(helper.getLevel(), farmland, pos, player, 5.0);
        check(helper.getLevel().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.FARMLAND), "Silk Step must not trample");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, ItemStack.EMPTY);
        farmland.getBlock().fallOn(helper.getLevel(), farmland, pos, player, 5.0);
        check(!helper.getLevel().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.FARMLAND), "without Silk Step a fall tramples (vanilla)");
        helper.succeed();
    }

    @GameTest
    public void lastStandGivesResistanceWithCooldown(GameTestHelper helper) {
        Mob zombie = helper.spawn(EntityTypes.ZOMBIE, MOB);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, "last_stand", 2));
        DamageSource source = helper.getLevel().damageSources().generic();
        net.mavenmc.enchanting.effect.ArmorReactions.afterDamage(zombie, source, 2, false);
        check(!zombie.hasEffect(MobEffects.RESISTANCE), "no Last Stand at full health");
        zombie.setHealth(4);
        net.mavenmc.enchanting.effect.ArmorReactions.afterDamage(zombie, source, 2, false);
        var effect = zombie.getEffect(MobEffects.RESISTANCE);
        check(effect != null && effect.getAmplifier() == 1 && effect.getDuration() == 60, "Last Stand II: Resistance II for 3 s, got " + effect);
        zombie.removeEffect(MobEffects.RESISTANCE);
        net.mavenmc.enchanting.effect.ArmorReactions.afterDamage(zombie, source, 2, false);
        check(!zombie.hasEffect(MobEffects.RESISTANCE), "Last Stand waits for its cooldown");
        helper.succeed();
    }

    @GameTest
    public void counterguardStrengthensAfterABlock(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, enchanted(helper, Items.SHIELD, "counterguard", 2));
        player.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
        net.mavenmc.enchanting.effect.ArmorReactions.afterDamage(player, helper.getLevel().damageSources().generic(), 0, true);
        var effect = player.getEffect(MobEffects.STRENGTH);
        check(effect != null && effect.getDuration() == 60, "Counterguard II: Strength for 3 s, got " + effect);
        helper.succeed();
    }

    @GameTest
    public void fragilityDoublesWear(GameTestHelper helper) {
        ItemStack sword = enchanted(helper, Items.IRON_SWORD, "fragility_curse", 1);
        int wear = EnchantmentHelper.processDurabilityChange(helper.getLevel(), sword, 1);
        check(wear == 2, "Curse of Fragility: one use costs 2, got " + wear);
        helper.succeed();
    }

    @GameTest
    public void irreparabilityBlocksAnvilAndGrindstoneRepair(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var access = net.minecraft.world.inventory.ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
        ItemStack cursed = enchanted(helper, Items.IRON_SWORD, "irreparability_curse", 1);
        cursed.setDamageValue(100);
        var anvil = new net.minecraft.world.inventory.AnvilMenu(1, player.getInventory(), access);
        anvil.getSlot(0).set(cursed.copy());
        anvil.getSlot(1).set(new ItemStack(Items.IRON_INGOT, 4));
        check(anvil.getSlot(2).getItem().isEmpty(), "a cursed sword must not be repaired at the anvil");
        ItemStack plain = new ItemStack(Items.IRON_SWORD);
        plain.setDamageValue(100);
        anvil.getSlot(0).set(plain);
        check(!anvil.getSlot(2).getItem().isEmpty(), "a normal sword is still repaired (vanilla)");
        var grindstone = new net.minecraft.world.inventory.GrindstoneMenu(2, player.getInventory(), access);
        grindstone.getSlot(0).set(cursed.copy());
        grindstone.getSlot(1).set(cursed.copy());
        check(grindstone.getSlot(2).getItem().isEmpty(), "two cursed swords are not combined at the grindstone");
        helper.succeed();
    }
}

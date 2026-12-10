package net.mavenmc.accessories.gametest;

import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketSlotUtils;
import eu.pb4.trinkets.api.TrinketsApi;
import java.lang.reflect.Method;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.accessories.Accessory;
import net.mavenmc.accessories.AccessoryItems;
import net.mavenmc.accessories.AccessoryKind;
import net.mavenmc.accessories.AccessoryAbilities;
import net.mavenmc.accessories.AccessoryLoot;
import net.mavenmc.accessories.EverlastingFoods;
import net.mavenmc.accessories.mimic.Mimic;
import net.mavenmc.accessories.mimic.MimicAndCampsites;
import net.mavenmc.accessories.TrueAccessories;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.Set;

/** Server game tests for True Accessories A1: slots, bonuses while worn, stacking rings, elytra slot. */
public final class TrueAccessoriesGameTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** The Trinkets inventory of a slot id {@code group/slot}, or {@code null}. */
    static TrinketInventory slot(LivingEntity entity, String slotId) {
        String[] parts = slotId.split("/");
        Map<String, Map<String, TrinketInventory>> groups = TrinketsApi.getAttachment(entity).getInventory();
        Map<String, TrinketInventory> group = groups.get(parts[0]);
        TrinketInventory inventory = group == null ? null : group.get(parts[1]);
        return inventory == null || inventory.getContainerSize() == 0 ? null : inventory;
    }

    private static ItemStack stack(Accessory accessory) {
        return new ItemStack(AccessoryItems.get(accessory));
    }

    @GameTest
    public void allAccessoriesAreRegistered(GameTestHelper helper) {
        for (Accessory accessory : Accessory.values()) {
            check(AccessoryItems.get(accessory) != null, accessory + " missing");
            check(BuiltInRegistries.ITEM.getKey(AccessoryItems.get(accessory))
                    .equals(TrueAccessories.id(accessory.itemId())), accessory + " has a wrong id");
            ItemStack stack = stack(accessory);
            check(stack.getMaxStackSize() == 1, accessory + " must not stack");
            check(!stack.isDamageableItem(), accessory + " must not lose durability");
            check(!stack.isEnchantable(), accessory + " must not be enchantable");
        }
        helper.succeed();
    }

    @GameTest
    public void playersHaveAllAccessorySlots(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        for (String slotId : AccessoryKind.allSlots()) {
            check(slot(player, slotId) != null, "players have no Trinkets slot " + slotId);
        }
        helper.succeed();
    }

    @GameTest
    public void accessoriesOnlyFitTheirSlots(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        for (Accessory accessory : Accessory.values()) {
            for (String slotId : AccessoryKind.allSlots()) {
                boolean fits = TrinketSlotUtils.mayPlace(slot(player, slotId).getOrCreateSlotAccess(0), stack(accessory));
                boolean expected = accessory.kind().slots().contains(slotId);
                check(fits == expected, accessory + (expected ? " does not fit " : " fits ") + slotId);
            }
        }
        check(TrinketSlotUtils.mayPlace(slot(player, AccessoryKind.ELYTRA_SLOT).getOrCreateSlotAccess(0),
                new ItemStack(Items.ELYTRA)), "the elytra does not fit the elytra slot");
        helper.succeed();
    }

    @GameTest
    public void bonusesApplyWhileWornAndIdenticalRingsStack(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        double baseDamage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double baseArmor = player.getAttributeValue(Attributes.ARMOR);
        slot(player, "hand/ring").setItem(0, stack(Accessory.DIAMOND_RING));
        slot(player, "offhand/ring").setItem(0, stack(Accessory.DIAMOND_RING));
        slot(player, "chest/necklace").setItem(0, stack(Accessory.IRON_SHIELD_NECKLACE));
        // Mock players are not ticked by the server; Trinkets updates the modifiers in the entity tick.
        tick(player);
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double armor = player.getAttributeValue(Attributes.ARMOR);
        check(Math.abs(damage - (baseDamage + 2.0)) < 1e-6,
                "two diamond rings should give +2 attack damage, got " + (damage - baseDamage));
        check(Math.abs(armor - (baseArmor + 1.0)) < 1e-6,
                "the iron shield necklace should give +1 armor, got " + (armor - baseArmor));
        slot(player, "hand/ring").setItem(0, ItemStack.EMPTY);
        slot(player, "offhand/ring").setItem(0, ItemStack.EMPTY);
        slot(player, "chest/necklace").setItem(0, ItemStack.EMPTY);
        tick(player);
        check(Math.abs(player.getAttributeValue(Attributes.ATTACK_DAMAGE) - baseDamage) < 1e-6,
                "attack damage bonus stays after taking the rings off");
        check(Math.abs(player.getAttributeValue(Attributes.ARMOR) - baseArmor) < 1e-6,
                "armor bonus stays after taking the necklace off");
        helper.succeed();
    }

    @GameTest
    public void everyBonusWorksWhileWornAndGoesAwayAfter(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        for (Accessory accessory : Accessory.values()) {
            TrinketInventory slot = slot(player, accessory.kind().slots().getFirst());
            java.util.List<Double> before = new java.util.ArrayList<>();
            for (Accessory.Bonus bonus : available(accessory)) {
                before.add(value(player, bonus));
            }
            slot.setItem(0, stack(accessory));
            tick(player);
            for (int i = 0; i < available(accessory).size(); i++) {
                Accessory.Bonus bonus = available(accessory).get(i);
                double expected = expected(before.get(i), player, bonus);
                check(Math.abs(value(player, bonus) - expected) < 1e-6, accessory + ": " + bonus.attribute()
                        + " should be " + expected + " while worn, is " + value(player, bonus));
            }
            slot.setItem(0, ItemStack.EMPTY);
            tick(player);
            for (int i = 0; i < available(accessory).size(); i++) {
                Accessory.Bonus bonus = available(accessory).get(i);
                check(Math.abs(value(player, bonus) - before.get(i)) < 1e-6,
                        accessory + ": " + bonus.attribute() + " bonus stays after taking it off");
            }
        }
        helper.succeed();
    }

    /** A3: chests of the listed structures give at most one accessory, only from their tier, and sometimes one. */
    @GameTest
    public void chestLootContainsAccessories(GameTestHelper helper) {
        checkLoot(helper, AccessoryLoot.SIMPLE_CHESTS, AccessoryLoot.SIMPLE);
        checkLoot(helper, AccessoryLoot.VALUABLE_CHESTS, AccessoryLoot.VALUABLE);
        helper.succeed();
    }

    private static void checkLoot(GameTestHelper helper, List<ResourceKey<LootTable>> chests, Set<Accessory> tier) {
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        for (ResourceKey<LootTable> key : chests) {
            LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
            int found = 0;
            for (int roll = 0; roll < 300; roll++) {
                int inChest = 0;
                for (ItemStack stack : table.getRandomItems(params)) {
                    Accessory accessory = accessoryOf(stack);
                    if (accessory != null) {
                        helper.assertTrue(tier.contains(accessory), accessory + " in " + key + " is from the wrong tier");
                        inChest += stack.getCount();
                    }
                }
                helper.assertTrue(inChest <= 1, key + " gave " + inChest + " accessories in one chest");
                found += inChest;
            }
            helper.assertTrue(found > 0, "no accessory in 300 rolls of " + key);
        }
    }

    private static Accessory accessoryOf(ItemStack stack) {
        for (Accessory accessory : Accessory.values()) {
            if (stack.is(AccessoryItems.get(accessory))) {
                return accessory;
            }
        }
        return null;
    }

    @GameTest
    public void rubyWorksLikeEmerald(GameTestHelper helper) {
        var level = helper.getLevel();
        check(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE)
                .get(net.mavenmc.accessories.RubyBlocks.ORE_RUBY).isPresent(), "placed feature ore_ruby missing");
        for (var ore : java.util.List.of(net.mavenmc.accessories.RubyBlocks.rubyOre,
                net.mavenmc.accessories.RubyBlocks.deepslateRubyOre)) {
            var state = ore.defaultBlockState();
            check(state.requiresCorrectToolForDrops(), ore + " must need the right tool");
            var pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
            level.setBlockAndUpdate(pos, state);
            var drops = net.minecraft.world.level.block.Block.getDrops(state, level, pos, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            check(drops.size() == 1 && drops.getFirst().is(net.mavenmc.accessories.RubyBlocks.ruby)
                    && drops.getFirst().getCount() == 1, ore + " should drop one ruby, drops " + drops);
            check(!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state), ore + " minable with stone");
            check(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state), ore + " not minable with iron");
        }
        helper.succeed();
    }

    /** Bonuses whose attribute exists here (True Combat stamina only when True Combat is installed). */
    private static java.util.List<Accessory.Bonus> available(Accessory accessory) {
        return accessory.bonuses().stream()
                .filter(b -> net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.containsKey(b.attributeId()))
                .toList();
    }

    private static double value(ServerPlayer player, Accessory.Bonus bonus) {
        return player.getAttributeValue(net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE
                .wrapAsHolder(net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE
                        .getValue(bonus.attributeId())));
    }

    /** The value a single bonus should give, starting from {@code before} (no other modifiers on that attribute). */
    private static double expected(double before, ServerPlayer player, Accessory.Bonus bonus) {
        double base = player.getAttributeBaseValue(net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE
                .wrapAsHolder(net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE
                        .getValue(bonus.attributeId())));
        return switch (bonus.operation()) {
            case ADD_VALUE -> before + bonus.amount();
            case ADD_MULTIPLIED_BASE -> before + base * bonus.amount();
            case ADD_MULTIPLIED_TOTAL -> before * (1.0 + bonus.amount());
        };
    }

    /** S1 abilities (owner decision 2026-12-08): each works while worn and stops when taken off. */
    @GameTest
    public void abilitiesWork(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        net.minecraft.server.level.ServerLevel level = helper.getLevel();

        // Night vision (Miner's Goggles) and water breathing (Diving Goggles).
        slot(player, "head/face").setItem(0, stack(Accessory.MINERS_GOGGLES));
        AccessoryAbilities.tick(player, true);
        check(player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "no night vision with miner's goggles");
        slot(player, "head/face").setItem(0, stack(Accessory.DIVING_GOGGLES));
        AccessoryAbilities.tick(player, true);
        check(!player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "night vision stays after taking them off");
        check(player.hasEffect(net.minecraft.world.effect.MobEffects.WATER_BREATHING), "no water breathing with diving goggles");
        slot(player, "head/face").setItem(0, ItemStack.EMPTY);
        AccessoryAbilities.tick(player, true);
        check(!player.hasEffect(net.minecraft.world.effect.MobEffects.WATER_BREATHING), "water breathing stays after taking them off");

        // Digging Claws: iron ore drops with the bare hand, diamond ore (iron tier) still not.
        net.minecraft.world.level.block.state.BlockState ironOre = net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState();
        net.minecraft.world.level.block.state.BlockState diamondOre = net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState();
        check(!player.hasCorrectToolForDrops(ironOre), "iron ore drops with the hand without claws");
        slot(player, "hand/glove").setItem(0, stack(Accessory.DIGGING_CLAWS));
        check(player.hasCorrectToolForDrops(ironOre), "digging claws do not mine iron ore");
        check(!player.hasCorrectToolForDrops(diamondOre), "digging claws mine above the stone tier");
        slot(player, "hand/glove").setItem(0, ItemStack.EMPTY);

        // Angler's Hat: +1 Luck of the Sea, +1 Lure (5 s).
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        int luck = net.minecraft.world.item.enchantment.EnchantmentHelper.getFishingLuckBonus(level, rod, player);
        float lure = net.minecraft.world.item.enchantment.EnchantmentHelper.getFishingTimeReduction(level, rod, player);
        slot(player, "head/hat").setItem(0, stack(Accessory.ANGLERS_HAT));
        check(net.minecraft.world.item.enchantment.EnchantmentHelper.getFishingLuckBonus(level, rod, player) == luck + 1,
                "angler's hat gives no luck of the sea");
        check(net.minecraft.world.item.enchantment.EnchantmentHelper.getFishingTimeReduction(level, rod, player) == lure + 5,
                "angler's hat gives no lure");
        slot(player, "head/hat").setItem(0, ItemStack.EMPTY);

        // Panic Necklace: speed after damage.
        slot(player, "chest/necklace").setItem(0, stack(Accessory.PANIC_NECKLACE));
        // The damage event itself is Fabric's; a fresh player is protected against damage right after spawning.
        AccessoryAbilities.onHurt(player);
        check(player.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "no speed after damage with the panic necklace");
        slot(player, "chest/necklace").setItem(0, ItemStack.EMPTY);

        // Rabbit-Foot Shoes: one double jump per air time, none without the shoes.
        player.setOnGround(false);
        check(!AccessoryAbilities.tryDoubleJump(player), "double jump without the shoes");
        slot(player, "feet/shoes").setItem(0, stack(Accessory.RABBIT_FOOT_SHOES));
        check(AccessoryAbilities.tryDoubleJump(player), "no double jump with the shoes");
        check(player.getDeltaMovement().y > 0.4, "double jump too weak: " + player.getDeltaMovement());
        check(!AccessoryAbilities.tryDoubleJump(player), "second double jump in the same air time");
        helper.succeed();
    }

    /** Right click puts an accessory on like armor (owner request 2026-12-10): free slot first, else swap. */
    @GameTest
    public void rightClickEquips(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        net.minecraft.world.InteractionHand main = net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(main, stack(Accessory.DIAMOND_RING));
        check(net.mavenmc.accessories.AccessoryEquip.equip(player, main, Accessory.DIAMOND_RING)
                && slot(player, "hand/ring").getItem(0).is(AccessoryItems.get(Accessory.DIAMOND_RING))
                && player.getItemInHand(main).isEmpty(), "first ring not put on");
        player.setItemInHand(main, stack(Accessory.EMERALD_RING));
        net.mavenmc.accessories.AccessoryEquip.equip(player, main, Accessory.EMERALD_RING);
        check(slot(player, "offhand/ring").getItem(0).is(AccessoryItems.get(Accessory.EMERALD_RING)),
                "second ring not in the other hand's slot");
        player.setItemInHand(main, stack(Accessory.AMETHYST_RING));
        net.mavenmc.accessories.AccessoryEquip.equip(player, main, Accessory.AMETHYST_RING);
        check(slot(player, "hand/ring").getItem(0).is(AccessoryItems.get(Accessory.AMETHYST_RING))
                && player.getItemInHand(main).is(AccessoryItems.get(Accessory.DIAMOND_RING)), "third ring did not swap");
        player.setItemInHand(main, stack(Accessory.COWBOY_HAT));
        net.mavenmc.accessories.AccessoryEquip.equip(player, main, Accessory.COWBOY_HAT);
        player.setItemInHand(main, stack(Accessory.COWBOY_HAT));
        check(!net.mavenmc.accessories.AccessoryEquip.equip(player, main, Accessory.COWBOY_HAT)
                && player.getItemInHand(main).getCount() == 1, "the same hat was swapped with itself");
        helper.succeed();
    }

    /** S5 (owner decision 2026-12-09): vampire fangs, lucky charm, crystal heart, snowshoes. */
    @GameTest
    public void s5AbilitiesWork(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ServerPlayer target = helper.makeMockServerPlayerInLevel();
        net.minecraft.server.level.ServerLevel level = helper.getLevel();

        // Vampire Fangs: 10 melee damage heal 2; 50 damage heal at most 6.
        slot(player, "head/hat").setItem(0, stack(Accessory.VAMPIRE_FANGS));
        player.setHealth(10);
        net.mavenmc.accessories.AccessoryCombatAbilities.afterDamage(target, level.damageSources().playerAttack(player), 10);
        check(Math.abs(player.getHealth() - 12) < 0.01, "vampire fangs healed to " + player.getHealth());
        player.setHealth(4);
        net.mavenmc.accessories.AccessoryCombatAbilities.afterDamage(target, level.damageSources().playerAttack(player), 50);
        check(Math.abs(player.getHealth() - 10) < 0.01, "vampire fangs heal more than 6: " + player.getHealth());

        // Lucky Charm: +1 Fortune – 100 diamond ores give more than 100 diamonds (without: exactly 100).
        net.minecraft.core.BlockPos orePos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        int without = diamonds(level, orePos, player, pickaxe);
        slot(player, "chest/necklace").setItem(0, stack(Accessory.LUCKY_CHARM));
        int with = diamonds(level, orePos, player, pickaxe);
        check(without == 100 && with > 110, "lucky charm fortune: " + without + " without, " + with + " with");

        // Crystal Heart: 30 max health (20 + 10).
        slot(player, "chest/necklace").setItem(0, stack(Accessory.CRYSTAL_HEART));
        tick(player);
        check(player.getMaxHealth() == 30, "crystal heart max health " + player.getMaxHealth());

        // Snowshoes: walk on powder snow, +30 % speed on snow.
        check(!net.minecraft.world.level.block.PowderSnowBlock.canEntityWalkOnPowderSnow(player), "walks on powder snow without snowshoes");
        slot(player, "feet/shoes").setItem(0, stack(Accessory.SNOWSHOES));
        check(net.minecraft.world.level.block.PowderSnowBlock.canEntityWalkOnPowderSnow(player), "snowshoes do not walk on powder snow");
        net.minecraft.core.BlockPos snow = new net.minecraft.core.BlockPos(3, 1, 3);
        helper.setBlock(snow, net.minecraft.world.level.block.Blocks.SNOW_BLOCK);
        player.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        player.setOnGround(true);
        double normal = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        net.mavenmc.accessories.AccessoryWornAbilities.updateSnowSpeed(player);
        double onSnow = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        check(onSnow > normal * 1.25, "snowshoes speed on snow " + normal + " -> " + onSnow);
        helper.succeed();
    }

    private static int diamonds(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, ServerPlayer player,
            ItemStack tool) {
        int count = 0;
        for (int i = 0; i < 100; i++) {
            for (ItemStack drop : net.minecraft.world.level.block.Block.getDrops(
                    net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState(), level, pos, null, player, tool)) {
                if (drop.is(Items.DIAMOND)) {
                    count += drop.getCount();
                }
            }
        }
        return count;
    }

    /** S2 abilities that work without chance (owner decision 2026-12-08). */
    @GameTest
    public void s2AbilitiesWork(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        net.minecraft.server.level.ServerLevel level = helper.getLevel();

        // Antidote Vessel: a 30 s poison is cut to 5 s.
        slot(player, "legs/belt").setItem(0, stack(Accessory.ANTIDOTE_VESSEL));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 600));
        net.mavenmc.accessories.AccessoryWornAbilities.cureEffects(player);
        check(player.getEffect(net.minecraft.world.effect.MobEffects.POISON).getDuration() <= 100, "antidote vessel does not shorten poison");

        // Universal Attractor: a nearby item moves towards the wearer.
        slot(player, "legs/belt").setItem(0, stack(Accessory.UNIVERSAL_ATTRACTOR));
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        net.minecraft.world.entity.item.ItemEntity item = helper.spawnItem(Items.STONE,
                new net.minecraft.world.phys.Vec3(4.5, 2.75, 1.5));
        item.setNoPickUpDelay();
        net.mavenmc.accessories.AccessoryWornAbilities.pullItems(player);
        check(item.getDeltaMovement().x < -0.5, "universal attractor does not pull the item: " + item.getDeltaMovement());
        item.discard();
        slot(player, "legs/belt").setItem(0, ItemStack.EMPTY);

        // Obsidian Skull: fire resistance after fire damage.
        slot(player, "legs/belt").setItem(0, stack(Accessory.OBSIDIAN_SKULL));
        net.mavenmc.accessories.AccessoryCombatAbilities.afterDamage(player, player.damageSources().inFire(), 1);
        check(player.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE), "obsidian skull gives no fire resistance");
        slot(player, "legs/belt").setItem(0, ItemStack.EMPTY);

        // Strider Shoes: stand on lava only while sneaking; no hot floor damage.
        net.minecraft.world.level.material.FluidState lava = net.minecraft.world.level.material.Fluids.LAVA.defaultFluidState();
        player.setShiftKeyDown(true);
        check(!player.canStandOnFluid(lava), "stands on lava without strider shoes");
        check(net.mavenmc.accessories.AccessoryCombatAbilities.allowDamage(player, player.damageSources().hotFloor(), 1),
                "hot floor blocked without strider shoes");
        slot(player, "feet/shoes").setItem(0, stack(Accessory.STRIDER_SHOES));
        check(player.canStandOnFluid(lava), "strider shoes do not stand on lava while sneaking");
        check(!net.mavenmc.accessories.AccessoryCombatAbilities.allowDamage(player, player.damageSources().hotFloor(), 1),
                "strider shoes do not block hot floor damage");
        player.setShiftKeyDown(false);
        check(!player.canStandOnFluid(lava), "strider shoes stand on lava without sneaking");
        slot(player, "feet/shoes").setItem(0, ItemStack.EMPTY);

        // Fire Gauntlet: a melee hit sets the target on fire.
        slot(player, "hand/glove").setItem(0, stack(Accessory.FIRE_GAUNTLET));
        ServerPlayer target = helper.makeMockServerPlayerInLevel();
        net.mavenmc.accessories.AccessoryCombatAbilities.afterDamage(target, player.damageSources().playerAttack(player), 1);
        check(target.getRemainingFireTicks() > 0, "fire gauntlet does not set the target on fire");

        // Pickaxe Heater: iron ore mined with a stone pickaxe drops an iron ingot.
        slot(player, "hand/glove").setItem(0, stack(Accessory.PICKAXE_HEATER));
        java.util.List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(
                net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState(), level, helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1)),
                null, player, new ItemStack(Items.STONE_PICKAXE));
        check(drops.stream().anyMatch(d -> d.is(Items.IRON_INGOT)), "pickaxe heater does not smelt iron ore: " + drops);
        slot(player, "hand/glove").setItem(0, ItemStack.EMPTY);

        // Drinking hat: eating bread takes 21 instead of 32 ticks.
        slot(player, "head/hat").setItem(0, stack(Accessory.NOVELTY_DRINKING_HAT));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        player.getFoodData().setFoodLevel(10);
        player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        check(player.getUseItemRemainingTicks() == 21, "drinking hat eating time: " + player.getUseItemRemainingTicks());
        player.stopUsingItem();
        helper.succeed();
    }

    /** S3: Everlasting Beef feeds without being used up, then cools down; it cooks into the steak and is found. */
    @GameTest
    public void everlastingFoodWorks(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        ItemStack beef = new ItemStack(EverlastingFoods.everlastingBeef);
        ItemStack result = beef.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(result.is(EverlastingFoods.everlastingBeef) && result.getCount() == 1,
                "everlasting beef was used up: " + result);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 13,
                "beef should give 3 food, food level " + player.getFoodData().getFoodLevel());
        helper.assertTrue(player.getCooldowns().isOnCooldown(result), "no cooldown after eating");
        helper.assertTrue(beef.getMaxStackSize() == 1, "everlasting beef stacks");

        var smelted = helper.getLevel().recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                new net.minecraft.world.item.crafting.SingleRecipeInput(beef), helper.getLevel());
        helper.assertTrue(smelted.isPresent() && smelted.get().value()
                        .assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(beef))
                        .is(EverlastingFoods.eternalSteak), "everlasting beef does not cook into the eternal steak");

        // The recipe book shows the steak recipes once the beef is in the inventory (unlock advancements loaded).
        for (String recipe : List.of("smelting", "smoking", "campfire_cooking")) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(TrueAccessories.id(
                    "recipes/food/eternal_steak_from_" + recipe)) != null, "unlock advancement missing: " + recipe);
        }
        var tables = helper.getLevel().getServer().reloadableRegistries();
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        LootTable butcher = tables.getLootTable(ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                net.minecraft.resources.Identifier.withDefaultNamespace("chests/village/village_butcher")));
        boolean found = false;
        for (int roll = 0; roll < 400 && !found; roll++) {
            found = butcher.getRandomItems(params).stream().anyMatch(s -> s.is(EverlastingFoods.everlastingBeef));
        }
        helper.assertTrue(found, "no everlasting beef in 400 butcher chests");
        helper.succeed();
    }

    /**
     * S4: the Mimic has Artifacts' values, rests as a chest while a player stands next to it, wakes on a right click
     * (owner decision 2026-12-09) and drops one accessory; a campsite builds with a chest or a Mimic.
     */
    @GameTest(maxTicks = 100)
    public void mimicAndCampsiteWork(GameTestHelper helper) {
        var level = helper.getLevel();
        Mimic mimic = helper.spawn(MimicAndCampsites.MIMIC, new net.minecraft.core.BlockPos(2, 2, 2));
        mimic.setDormant(true);
        helper.assertTrue(mimic.getMaxHealth() == 60, "mimic health " + mimic.getMaxHealth());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(mimic.getX() + 1.5, mimic.getY(), mimic.getZ());
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(mimic.isResting() && mimic.getTarget() == null, "the mimic woke without a right click");
            mimic.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND, Vec3.ZERO);
            helper.assertTrue(!mimic.isResting(), "right click did not wake the mimic");
            mimicDropsAndCampsite(helper, mimic);
        });
    }

    private void mimicDropsAndCampsite(GameTestHelper helper, Mimic mimic) {
        var level = helper.getLevel();
        mimic.hurtServer(level, level.damageSources().generic(), 1000);
        var area = new net.minecraft.world.phys.AABB(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)).inflate(8);
        long accessories = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area).stream()
                .filter(item -> accessoryOf(item.getItem()) != null
                        || item.getItem().is(EverlastingFoods.everlastingBeef))
                .count();
        helper.assertTrue(accessories == 1, "the mimic dropped " + accessories + " accessories");

        var feature = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.FEATURE)
                .getValue(TrueAccessories.id("campsite"));
        helper.assertTrue(feature != null, "campsite feature missing");
        helper.assertTrue(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE)
                .containsKey(MimicAndCampsites.UNDERGROUND_CAMPSITE), "campsite placement missing");
        net.minecraft.core.BlockPos origin = helper.absolutePos(new net.minecraft.core.BlockPos(4, 2, 4));
        feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), origin);
        helper.assertTrue(level.getBlockState(origin).is(net.minecraft.tags.BlockTags.CAMPFIRES), "no campfire");
        boolean chest = net.minecraft.core.BlockPos.betweenClosedStream(origin.offset(-2, 0, -2), origin.offset(2, 0, 2))
                .anyMatch(pos -> level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CHEST)
                        || level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.TRAPPED_CHEST));
        boolean newMimic = !level.getEntitiesOfClass(Mimic.class, new net.minecraft.world.phys.AABB(origin).inflate(3)).isEmpty();
        helper.assertTrue(chest || newMimic, "campsite without chest or mimic");
        helper.succeed();
    }

    /**
     * Benchmark (A5, re-measured for 0.2.0; docs/benchmarks): extra cost of a player tick with all nine accessory slots
     * filled – once with bonus pieces, once with the pieces whose abilities work every tick (magnet, mount speed,
     * night vision, grass hunger, auto-smelt check) – the cost of putting a piece on or taking it off, and the tick of
     * a resting and of an awake Mimic.
     */
    @GameTest(maxTicks = 400)
    public void benchmarkWornAccessories(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Accessory[] bonuses = {Accessory.DIAMOND_CROWN, Accessory.MINERS_GOGGLES, Accessory.NETHERITE_NECKLACE,
                Accessory.EMERALD_RING, Accessory.LEATHER_GLOVES, Accessory.GOLDEN_BELT, Accessory.RUNNING_SHOES};
        Accessory[] abilities = {Accessory.COWBOY_HAT, Accessory.MINERS_GOGGLES, Accessory.PANIC_NECKLACE,
                Accessory.EMERALD_RING, Accessory.PICKAXE_HEATER, Accessory.UNIVERSAL_ATTRACTOR, Accessory.ROOTED_BOOTS};
        int rounds = 1_000;
        double[] bonusCost = measure(player, bonuses, rounds);
        double[] abilityCost = measure(player, abilities, rounds);

        // Putting a piece on or taking it off (Trinkets recomputes its modifiers on the next tick).
        TrinketInventory belt = slot(player, "legs/belt");
        ItemStack piece = belt.getItem(0);
        long[] swaps = new long[rounds];
        for (int i = 0; i < rounds; i++) {
            long start = System.nanoTime();
            belt.setItem(0, i % 2 == 0 ? ItemStack.EMPTY : piece);
            player.doTick();
            swaps[i] = System.nanoTime() - start;
        }
        java.util.Arrays.sort(swaps);
        double swapMicros = swaps[rounds / 2] / 1000.0 - abilityCost[1];

        // Mimic: resting (a player 3 blocks away, so it ticks every tick) and awake.
        Mimic mimic = helper.spawn(MimicAndCampsites.MIMIC, new net.minecraft.core.BlockPos(2, 2, 2));
        player.setPos(mimic.getX() + 3, mimic.getY(), mimic.getZ());
        mimic.setDormant(true);
        double resting = mimicTickMicros(mimic, rounds);
        mimic.setDormant(false);
        double awake = mimicTickMicros(mimic, rounds);
        mimic.discard();

        org.slf4j.LoggerFactory.getLogger("true_accessories/benchmark").info(
                "[benchmark] True Accessories: player tick {} us empty; bonus set {} us (+{} us); ability set {} us "
                        + "(+{} us); putting on or taking off a piece +{} us; mimic tick {} us resting, {} us awake",
                f2(bonusCost[0]), f2(bonusCost[1]), f2(bonusCost[1] - bonusCost[0]), f2(abilityCost[1]),
                f2(abilityCost[1] - abilityCost[0]), f2(swapMicros), f2(resting), f2(awake));
        // Generous guard for shared CI machines (budget: +0.5 ms per tick for the whole mod).
        check(bonusCost[1] - bonusCost[0] < 500, "worn accessories cost too much per tick");
        check(abilityCost[1] - abilityCost[0] < 500, "accessory abilities cost too much per tick");
        helper.succeed();
    }

    /** Median tick time empty and with the set worn; warmed up, then alternating blocks (CI noise hits both). */
    private static double[] measure(ServerPlayer player, Accessory[] set, int rounds) {
        int blocks = 5;
        double[] empty = new double[blocks];
        double[] full = new double[blocks];
        for (int b = -2; b < blocks; b++) {
            wearAll(player, set, false);
            double e = tickMicros(player, rounds);
            wearAll(player, set, true);
            double f = tickMicros(player, rounds);
            if (b >= 0) {
                empty[b] = e;
                full[b] = f;
            }
        }
        java.util.Arrays.sort(empty);
        java.util.Arrays.sort(full);
        return new double[] {empty[blocks / 2], full[blocks / 2]};
    }

    private static double mimicTickMicros(Mimic mimic, int rounds) {
        for (int i = 0; i < rounds; i++) {
            mimic.tick();
        }
        long[] times = new long[rounds];
        for (int i = 0; i < rounds; i++) {
            long start = System.nanoTime();
            mimic.tick();
            times[i] = System.nanoTime() - start;
        }
        java.util.Arrays.sort(times);
        return times[rounds / 2] / 1000.0;
    }

    private static String f2(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    private static void wearAll(ServerPlayer player, Accessory[] set, boolean on) {
        for (Accessory accessory : set) {
            slot(player, accessory.kind().slots().getFirst()).setItem(0, on ? stack(accessory) : ItemStack.EMPTY);
        }
        slot(player, "offhand/ring").setItem(0, on ? stack(Accessory.EMERALD_RING) : ItemStack.EMPTY);
        slot(player, AccessoryKind.ELYTRA_SLOT).setItem(0, on ? new ItemStack(Items.ELYTRA) : ItemStack.EMPTY);
        player.doTick();
    }

    /** Median microseconds of one player tick. */
    private static double tickMicros(ServerPlayer player, int rounds) {
        long[] times = new long[rounds];
        for (int i = 0; i < rounds; i++) {
            long start = System.nanoTime();
            player.doTick();
            // 0.2.0: the per-player ability tick of the server tick event (effects every 10th tick, as in game).
            net.mavenmc.accessories.AccessoryAbilities.tick(player, i % 10 == 0);
            times[i] = System.nanoTime() - start;
        }
        java.util.Arrays.sort(times);
        return times[rounds / 2] / 1000.0;
    }

    private static void tick(ServerPlayer player) {
        for (int i = 0; i < 3; i++) {
            player.doTick();
        }
    }

    @GameTest
    public void elytraInItsSlotLetsThePlayerGlide(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        slot(player, AccessoryKind.ELYTRA_SLOT).setItem(0, new ItemStack(Items.ELYTRA));
        tick(player);
        player.setOnGround(false);
        check(canGlide(player), "an elytra in the elytra slot does not let the player glide");
        helper.succeed();
    }

    /** {@code LivingEntity.canGlide()} is protected; the test reads it the way the game does each tick. */
    private static boolean canGlide(LivingEntity entity) {
        try {
            Method method = LivingEntity.class.getDeclaredMethod("canGlide");
            method.setAccessible(true);
            return (boolean) method.invoke(entity);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("canGlide not readable: " + e);
        }
    }
}

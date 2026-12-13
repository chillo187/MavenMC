package net.mavenmc.weapons.gametest;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.weapons.LongbowItem;
import net.mavenmc.weapons.RangedItems;
import net.mavenmc.weapons.RangedTier;
import net.mavenmc.weapons.TieredBowItem;
import net.mavenmc.weapons.TieredCrossbowItem;
import net.mavenmc.weapons.TrueWeapons;
import net.mavenmc.weapons.WeaponItems;
import net.mavenmc.weapons.WeaponKind;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.List;
import net.mavenmc.weapons.dummy.TrainingDummies;
import net.mavenmc.weapons.dummy.TrainingDummy;
import net.mavenmc.weapons.hitmarker.HitMarkers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Server game tests for True Weapons: registration, stats and the True Combat connection (True Combat is loaded). */
public final class TrueWeaponsGameTest {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("true_weapons");
    /** Player base values: 1 damage, 4 attacks per second. */
    private static final double BASE_DAMAGE = 1.0;
    private static final double BASE_SPEED = 4.0;

    private static double modifier(ItemStack stack, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return modifiers.modifiers().stream().filter(entry -> entry.attribute().equals(attribute))
                .mapToDouble(entry -> entry.modifier().amount()).sum();
    }

    @GameTest
    public void allWeaponsAreRegistered(GameTestHelper helper) {
        int count = WeaponItems.all().size();
        if (count != 56) {
            throw new AssertionError("expected 56 weapons, got " + count);
        }
        for (WeaponItems.Weapon weapon : WeaponItems.all()) {
            Identifier id = BuiltInRegistries.ITEM.getKey(weapon.item());
            if (!id.equals(TrueWeapons.id(weapon.material().id() + "_" + weapon.kind().id()))) {
                throw new AssertionError("unexpected id " + id);
            }
            ItemStack stack = new ItemStack(weapon.item());
            if (!stack.isDamageableItem()) {
                throw new AssertionError(id + " has no durability");
            }
            double speed = BASE_SPEED + modifier(stack, Attributes.ATTACK_SPEED);
            if (Math.abs(speed - weapon.kind().attackSpeed()) > 1.0E-4) {
                throw new AssertionError(id + " attack speed " + speed + ", expected " + weapon.kind().attackSpeed());
            }
        }
        helper.succeed();
    }

    @GameTest
    public void statsFollowTheVanillaSword(GameTestHelper helper) {
        // Iron: vanilla iron sword damage 6 (spec 2.3 examples).
        expectDamage(helper, "iron_dagger", 4);
        expectDamage(helper, "iron_katana", 6);
        expectDamage(helper, "iron_greatsword", 10);
        expectDamage(helper, "iron_hammer", 9);
        // Amethyst: diamond damage, 75 % of diamond durability (owner decision 2026-12-05).
        expectDamage(helper, "amethyst_katana", 7);
        expectDamage(helper, "diamond_katana", 7);
        ItemStack amethyst = stack("amethyst_katana");
        if (amethyst.getMaxDamage() != 1171) {
            throw new AssertionError("amethyst durability " + amethyst.getMaxDamage());
        }
        if (!stack("netherite_hammer").has(DataComponents.DAMAGE_RESISTANT)) {
            throw new AssertionError("netherite weapons must resist fire");
        }
        helper.succeed();
    }

    @GameTest
    public void weaponsCarryTheirTrueCombatType(GameTestHelper helper) {
        if (!FabricLoader.getInstance().isModLoaded("true_combat")) {
            throw new AssertionError("True Combat is expected in the game test environment");
        }
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(Identifier.fromNamespaceAndPath("true_combat", "weapon"));
        var weaponTypes = helper.getLevel().registryAccess()
                .lookupOrThrow(ResourceKey.<Object>createRegistryKey(Identifier.fromNamespaceAndPath("true_combat", "weapon_type")));
        for (WeaponItems.Weapon weapon : WeaponItems.all()) {
            ItemStack stack = new ItemStack(weapon.item());
            Object value = stack.get(type);
            if (value == null) {
                throw new AssertionError(BuiltInRegistries.ITEM.getKey(weapon.item()) + " has no weapon type");
            }
            String encoded = encode(type, value);
            Identifier expected = weapon.kind().weaponType();
            if (!encoded.contains(expected.toString())) {
                throw new AssertionError(BuiltInRegistries.ITEM.getKey(weapon.item()) + " has " + encoded);
            }
            if (!weaponTypes.containsKey(expected)) {
                throw new AssertionError("weapon type " + expected + " is not loaded");
            }
        }
        if (WeaponKind.values().length != 7) {
            throw new AssertionError("expected 7 weapon kinds");
        }
        helper.succeed();
    }

    @GameTest
    public void rangedWeaponsHaveTheirTiers(GameTestHelper helper) {
        if (RangedItems.all().size() != 10) {
            throw new AssertionError("expected 10 ranged weapons, got " + RangedItems.all().size());
        }
        expectDurability("bamboo_bow", 500);
        expectDurability("breeze_longbow", 1000);
        expectDurability("longbow", 384);
        expectDurability("blaze_crossbow", 850);
        if (!(stack("breeze_longbow").getItem() instanceof LongbowItem longbow)
                || Math.abs(longbow.damageMultiplier() - RangedTier.BREEZE.damage() * LongbowItem.EXTRA_DAMAGE) > 1.0E-4) {
            throw new AssertionError("breeze longbow damage multiplier");
        }
        if (!(stack("blaze_bow").getItem() instanceof TieredBowItem bow) || bow.tier() != RangedTier.BLAZE) {
            throw new AssertionError("blaze bow tier");
        }
        if (!(stack("bamboo_crossbow").getItem() instanceof TieredCrossbowItem crossbow) || crossbow.tier() != RangedTier.BAMBOO) {
            throw new AssertionError("bamboo crossbow tier");
        }
        helper.succeed();
    }

    @GameTest
    public void everyWeaponHasARecipe(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();
        for (WeaponItems.Weapon weapon : WeaponItems.all()) {
            String path = BuiltInRegistries.ITEM.getKey(weapon.item()).getPath();
            expectRecipe(recipes, weapon.material().id().equals("netherite") ? path + "_smithing" : path);
        }
        for (var item : RangedItems.all()) {
            expectRecipe(recipes, BuiltInRegistries.ITEM.getKey(item).getPath());
        }
        // The katana shape with iron ingots crafts the iron katana (diagonal blade, stick bottom left).
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack stick = new ItemStack(Items.STICK);
        CraftingInput input = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, ItemStack.EMPTY, iron,
                ItemStack.EMPTY, iron, ItemStack.EMPTY, stick, ItemStack.EMPTY, ItemStack.EMPTY));
        var match = recipes.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        if (match.isEmpty() || !match.get().id().identifier().equals(TrueWeapons.id("iron_katana"))) {
            throw new AssertionError("katana shape crafts " + match.map(h -> h.id().identifier().toString()).orElse("nothing"));
        }
        helper.succeed();
    }

    @GameTest
    public void hitMarkersOnlyForTheShootersProjectiles(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        LivingEntity target = husk(helper);
        Entity arrow = arrow(level);
        helper.assertTrue(HitMarkers.shooter(target, arrowHit(level, arrow, player)) == player,
                "own arrow gives a hit marker");
        helper.assertTrue(HitMarkers.shooter(target, level.damageSources().playerAttack(player)) == null,
                "melee gives no hit marker");
        helper.assertTrue(HitMarkers.shooter(target, arrowHit(level, arrow, null)) == null,
                "arrow without a shooter gives no hit marker");
        helper.assertTrue(HitMarkers.shooter(player, arrowHit(level, arrow, player)) == null,
                "shooting yourself gives no hit marker");
        helper.succeed();
    }

    @GameTest
    public void trainingDummyNeverDies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TrainingDummy dummy = helper.spawn(TrainingDummies.TYPE, new BlockPos(1, 1, 1));
        dummy.hurtServer(level, level.damageSources().generic(), 5000.0F);
        helper.assertTrue(dummy.isAlive() && dummy.getHealth() == dummy.getMaxHealth(),
                "a huge hit is shown but the dummy is refilled and stays");
        dummy.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
        helper.assertTrue(dummy.isRemoved(), "/kill removes the dummy");
        helper.succeed();
    }

    /** Cost of the hit-marker check per damage event (it runs for every damage on the server). */
    @GameTest
    public void hitMarkerBenchmark(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        LivingEntity target = husk(helper);
        DamageSource arrowHit = arrowHit(level, arrow(level), player);
        DamageSource generic = level.damageSources().generic();
        double withArrow = medianDamageMillis(level, target, arrowHit);
        double withGeneric = medianDamageMillis(level, target, generic);
        long start = System.nanoTime();
        int marked = 0;
        for (int i = 0; i < 100_000; i++) {
            if (HitMarkers.shooter(target, (i & 1) == 0 ? arrowHit : generic) != null) {
                marked++;
            }
        }
        double checkMicros = (System.nanoTime() - start) / 1000.0 / 100_000;
        LOGGER.info("[benchmark] True Weapons hit marker: check {} µs per damage event; full damage "
                + "event median {} ms (arrow) vs {} ms (generic); {} marked", String.format("%.4f", checkMicros),
                String.format("%.4f", withArrow), String.format("%.4f", withGeneric), marked);
        helper.assertTrue(marked == 50_000, "every second event is an arrow hit");
        helper.assertTrue(withArrow < 0.5, "damage event with hit marker below 0.5 ms (CI guard)");
        helper.succeed();
    }

    // 26.3 has no EntityType constants: types are looked up by id.
    @SuppressWarnings("unchecked")
    private static LivingEntity husk(GameTestHelper helper) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        return helper.spawnWithNoFreeWill(type, 1.5F, 1, 1.5F);
    }

    private static Entity arrow(ServerLevel level) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("arrow"))
                .create(level, EntitySpawnReason.COMMAND);
    }

    private static DamageSource arrowHit(ServerLevel level, Entity arrow, Entity shooter) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(DamageTypes.ARROW), arrow, shooter);
    }

    private static double medianDamageMillis(ServerLevel level, LivingEntity target, DamageSource source) {
        double[] samples = new double[501];
        for (int i = 0; i < samples.length; i++) {
            target.setHealth(target.getMaxHealth());
            long start = System.nanoTime();
            // Rising damage: during the invulnerability time only damage above the last hit counts.
            target.hurtServer(level, source, 0.5F + i * 0.01F);
            samples[i] = (System.nanoTime() - start) / 1.0E6;
        }
        java.util.Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static void expectRecipe(RecipeManager recipes, String path) {
        if (recipes.byKey(ResourceKey.create(Registries.RECIPE, TrueWeapons.id(path))).isEmpty()) {
            throw new AssertionError("missing recipe " + path);
        }
    }

    private static void expectDurability(String path, int expected) {
        int durability = stack(path).getMaxDamage();
        if (durability != expected) {
            throw new AssertionError(path + " durability " + durability + ", expected " + expected);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> String encode(DataComponentType<T> type, Object value) {
        return type.codec().encodeStart(JsonOps.INSTANCE, (T) value).getOrThrow().toString();
    }

    private static ItemStack stack(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(TrueWeapons.id(path)));
    }

    private static void expectDamage(GameTestHelper helper, String path, double expected) {
        double damage = BASE_DAMAGE + modifier(stack(path), Attributes.ATTACK_DAMAGE);
        if (Math.abs(damage - expected) > 1.0E-4) {
            throw new AssertionError(path + " damage " + damage + ", expected " + expected);
        }
    }

    /** Experiment (not for main): arrows at partial draw against a husk close ahead; logs trajectory and damage. */
    @GameTest(maxTicks = 2000)
    public void zzArrowExperiment(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setOnGround(true);
        ServerLevel level = helper.getLevel();
        net.minecraft.world.phys.Vec3 base = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 0.5));
        player.getInventory().add(new ItemStack(Items.ARROW, 64));
        String[] bows = {"vanilla", "longbow"};
        double[] distances = {1.5, 2.5, 4.0, 6.0};
        int[] draws = {3, 5, 8, 12, 20, 30, 45};
        List<Runnable> shots = new java.util.ArrayList<>();
        for (String bowName : bows) {
            for (double d : distances) {
                for (int draw : draws) {
                    if (bowName.equals("vanilla") && draw > 20) {
                        continue;
                    }
                    shots.add(() -> shoot(helper, level, player, base, bowName, d, draw));
                }
            }
        }
        for (int i = 0; i < shots.size(); i++) {
            helper.runAfterDelay(5 + i * 40L, shots.get(i));
        }
        helper.runAfterDelay(10 + shots.size() * 40L, helper::succeed);
    }

    private static void shoot(GameTestHelper helper, ServerLevel level, ServerPlayer player, net.minecraft.world.phys.Vec3 base,
            String bowName, double d, int draw) {
        player.snapTo(base.x, base.y, base.z, 0, 0);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        Mob husk = (Mob) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk")).create(level, EntitySpawnReason.COMMAND);
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.snapTo(base.x, base.y, base.z + d, 0, 0);
        level.addFreshEntity(husk);
        ItemStack bow = bowName.equals("vanilla") ? new ItemStack(Items.BOW) : stack("longbow");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, bow);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW, 64));
        player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - draw);
        player.stopUsingItem();
        List<net.minecraft.world.entity.projectile.arrow.AbstractArrow> arrows = level.getEntitiesOfClass(
                net.minecraft.world.entity.projectile.arrow.AbstractArrow.class, player.getBoundingBox().inflate(3),
                a -> a.tickCount == 0);
        net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow = arrows.isEmpty() ? null : arrows.get(0);
        StringBuilder path = new StringBuilder();
        if (arrow != null) {
            path.append(String.format(java.util.Locale.ROOT, "v0=%.2f start(y%.2f z%.2f)", arrow.getDeltaMovement().length(),
                    arrow.getY() - base.y, arrow.getZ() - base.z));
            for (int t = 1; t <= 12; t++) {
                helper.runAfterDelay(t, () -> path.append(String.format(java.util.Locale.ROOT, " [y%.2f z%.2f%s]",
                        arrow.getY() - base.y, arrow.getZ() - base.z, arrow.isRemoved() ? " gone" : "")));
            }
        }
        helper.runAfterDelay(30, () -> {
            net.minecraft.world.phys.AABB box = husk.getBoundingBox();
            LOGGER.info("ARROWEXP {} d={} draw={} dmg={} husk(y{}..{} z{}..{}) {}", bowName, d, draw,
                    husk.getMaxHealth() - husk.getHealth(), String.format(java.util.Locale.ROOT, "%.2f", box.minY - base.y),
                    String.format(java.util.Locale.ROOT, "%.2f", box.maxY - base.y),
                    String.format(java.util.Locale.ROOT, "%.2f", box.minZ - base.z),
                    String.format(java.util.Locale.ROOT, "%.2f", box.maxZ - base.z), arrow == null ? "NO ARROW" : path);
            husk.discard();
            if (arrow != null) {
                arrow.discard();
            }
        });
    }
}

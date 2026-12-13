package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.frilllizard.FrillLizard;
import net.mavenmc.monsters.frilllizard.FrillLizards;
import net.mavenmc.monsters.frilllizard.LizardSpit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;

/** Server game tests for the Frill Lizard (owner concept sheet and behaviour 2026-12-13). */
public final class FrillLizardGameTest {

    @SuppressWarnings("unchecked")
    private static LivingEntity mob(GameTestHelper helper, String name, float x, float z) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
        return helper.spawnWithNoFreeWill(type, x, 1, z);
    }

    /** Neutral: it never hunts; it runs from players who do not sneak, not from those who sneak or play creative. */
    @GameTest
    public void frillLizardFearsOnlyPlayersWhoDoNotSneak(GameTestHelper helper) {
        FrillLizard lizard = helper.spawn(FrillLizards.FRILL_LIZARD, 2.5F, 1.0F, 2.5F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(lizard.getTarget() == null, "it hunts");
        helper.assertTrue(lizard.fearsPlayer(player), "it does not run from a walking player");
        player.setShiftKeyDown(true);
        helper.assertTrue(!lizard.fearsPlayer(player), "it runs from a sneaking player");
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(!lizard.fearsPlayer(creative), "it runs from a player in creative mode");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(FrillLizards.spawnEgg), FrillLizards.FRILL_LIZARD),
                "spawn egg");
        helper.succeed();
    }

    /** Golden carrots tame it, each with a 10 % chance; other food does nothing. Tamed, it fears nobody. */
    @GameTest
    public void frillLizardIsTamedWithGoldenCarrots(GameTestHelper helper) {
        FrillLizard lizard = helper.spawn(FrillLizards.FRILL_LIZARD, 2.5F, 1.0F, 2.5F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 64));
        for (int i = 0; i < 40; i++) {
            lizard.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(!lizard.isTame(), "plain carrots tamed it");
        int carrots = 0;
        while (!lizard.isTame() && carrots < 300) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_CARROT, 2));
            lizard.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "the golden carrot was not eaten");
            carrots++;
        }
        helper.assertTrue(lizard.isTame() && lizard.isOwnedBy(player), "300 golden carrots did not tame it");
        helper.assertTrue(!lizard.fearsPlayer(player), "tamed, it still runs away");
        helper.succeed();
    }

    /** Attacked, it spits at the attacker (poison and blindness for 20 s), flees and buries itself: gone. */
    @GameTest(maxTicks = 240)
    public void frillLizardSpitsFleesAndBuriesItself(GameTestHelper helper) {
        FrillLizard lizard = helper.spawn(FrillLizards.FRILL_LIZARD, 2.5F, 1.0F, 2.5F);
        LivingEntity cow = mob(helper, "cow", 2.5F, 6.5F);
        lizard.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(cow), 1.0F);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(LizardSpit.class, lizard.getBoundingBox().inflate(4.0))
                .isEmpty(), "it did not spit");
        boolean[] burrowed = new boolean[1];
        helper.onEachTick(() -> burrowed[0] |= lizard.isBurrowing());
        helper.succeedWhen(() -> {
            helper.assertTrue(cow.hasEffect(MobEffects.POISON) && cow.hasEffect(MobEffects.BLINDNESS),
                    "the spit did not poison and blind");
            helper.assertTrue(burrowed[0], "it did not bury itself");
            helper.assertTrue(lizard.isRemoved(), "it is still there");
        });
    }

    /** Tamed, it does not flee or bury itself when attacked (and never spits at its owner). */
    @GameTest(maxTicks = 140)
    public void frillLizardTamedStays(GameTestHelper helper) {
        FrillLizard lizard = helper.spawn(FrillLizards.FRILL_LIZARD, 2.5F, 1.0F, 2.5F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        lizard.tame(player);
        LivingEntity cow = mob(helper, "cow", 2.5F, 6.5F);
        lizard.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(cow), 1.0F);
        lizard.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(!lizard.isRemoved() && !lizard.isBurrowing(), "the tamed lizard buried itself");
            helper.succeed();
        });
    }

    /** Ridden without a saddle it throws its rider off after 3 s; saddled it carries them and can be steered. */
    @GameTest(maxTicks = 200)
    public void frillLizardNeedsASaddle(GameTestHelper helper) {
        FrillLizard bare = helper.spawn(FrillLizards.FRILL_LIZARD, 1.5F, 1.0F, 1.5F);
        FrillLizard saddled = helper.spawn(FrillLizards.FRILL_LIZARD, 5.5F, 1.0F, 5.5F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        bare.tame(player);
        saddled.tame(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
        saddled.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(saddled.hasSaddle() && player.getMainHandItem().isEmpty(), "the saddle was not put on");
        LivingEntity riderA = mob(helper, "cow", 1.5F, 3.5F);
        LivingEntity riderB = mob(helper, "cow", 5.5F, 3.5F);
        riderA.startRiding(bare, true, false);
        riderB.startRiding(saddled, true, false);
        helper.assertTrue(bare.isVehicle() && saddled.isVehicle(), "nobody got on");
        helper.runAfterDelay(FrillLizard.THROW_OFF_TICKS + 20, () -> {
            helper.assertTrue(!bare.isVehicle(), "without a saddle it did not throw its rider off");
            helper.assertTrue(saddled.isVehicle(), "saddled, it threw its rider off");
            helper.succeed();
        });
    }
}

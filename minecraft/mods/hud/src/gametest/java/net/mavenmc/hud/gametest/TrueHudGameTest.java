package net.mavenmc.hud.gametest;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.hud.mixin.ArmadilloAccessor;
import net.mavenmc.hud.mixin.ZombieVillagerAccessor;
import net.mavenmc.hud.server.InspectorServer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Server game tests for the server part of True HUD (I3), run on a headless dedicated server: they also prove that
 * True HUD starts on a dedicated server without client classes and that its server mixins apply.
 */
public final class TrueHudGameTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    @GameTest
    public void containerContentsAreCombined(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        check(helper.getLevel().getBlockEntity(pos) instanceof Container, "no chest block entity");
        Container chest = (Container) helper.getLevel().getBlockEntity(pos);
        chest.setItem(0, new ItemStack(Items.APPLE, 3));
        chest.setItem(5, new ItemStack(Items.APPLE, 2));
        chest.setItem(9, new ItemStack(Items.STICK, 1));
        List<ItemStack> items = InspectorServer.combine(chest);
        check(items.size() == 2, "expected 2 combined entries, got " + items.size());
        check(items.get(0).is(Items.APPLE) && items.get(0).getCount() == 5, "apples should be combined to 5");
        check(chest.getItem(0).getCount() == 3, "combining must not change the chest");
        helper.succeed();
    }

    @GameTest
    public void timerAccessorsWork(GameTestHelper helper) {
        ZombieVillager zombie = helper.spawn(EntityTypes.ZOMBIE_VILLAGER, new BlockPos(1, 2, 1));
        check(((ZombieVillagerAccessor) zombie).trueHud$conversionTime() >= 0, "cure time not readable");
        Armadillo armadillo = helper.spawn(EntityTypes.ARMADILLO, new BlockPos(2, 2, 2));
        check(((ArmadilloAccessor) armadillo).trueHud$scuteTime() > 0, "scute time not readable");
        helper.succeed();
    }
}

package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.ashguardian.AshGuardian;
import net.mavenmc.monsters.ashguardian.AshGuardians;
import net.mavenmc.monsters.flameghost.FlameGhost;
import net.mavenmc.monsters.flameghost.FlameGhosts;
import net.mavenmc.monsters.magmabeetle.MagmaBeetle;
import net.mavenmc.monsters.magmabeetle.MagmaBeetles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;

/** Server game tests for the Ash Guardian, the Flame Ghost and the Magma Beetle (owner concept sheets 2026-12-13). */
public final class MoreMonstersGameTest {

    /** A husk: does not burn in daylight, so fire on it comes only from an attack. 26.3 has no EntityType constants. */
    @SuppressWarnings("unchecked")
    private static LivingEntity husk(GameTestHelper helper, float x, float z) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        return helper.spawnWithNoFreeWill(type, x, 1, z);
    }

    /** A monster without AI at (x, 1, z) looking south (+z). */
    private static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, float x, float z) {
        T mob = helper.spawnWithNoFreeWill(type, x, 1, z);
        mob.setYRot(0.0F);
        mob.setYHeadRot(0.0F);
        mob.setYBodyRot(0.0F);
        mob.setXRot(0.0F);
        return mob;
    }

    private static void assertValues(GameTestHelper helper, Mob mob, String name, double health, double armour,
            float width, float height, Item egg) {
        helper.assertTrue(mob.getAttributeValue(Attributes.MAX_HEALTH) == health, name + ": max health");
        helper.assertTrue(mob.getAttributeValue(Attributes.ARMOR) == armour, name + ": armour");
        helper.assertTrue(mob.fireImmune(), name + ": not fire immune");
        helper.assertTrue(mob.getBbWidth() == width && mob.getBbHeight() == height, name + ": hitbox "
                + mob.getBbWidth() + " x " + mob.getBbHeight());
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(egg), mob.getType()), name + ": spawn egg");
    }

    /** Players on sight and whoever hurts it (game-test mock players count as creative, so the goals are checked). */
    private static void assertHostile(GameTestHelper helper, Mob mob, String name) {
        boolean huntsPlayers = false;
        boolean fightsBack = false;
        try {
            java.lang.reflect.Field field = Mob.class.getDeclaredField("targetSelector");
            field.setAccessible(true);
            GoalSelector targets = (GoalSelector) field.get(mob);
            java.lang.reflect.Field type = NearestAttackableTargetGoal.class.getDeclaredField("targetType");
            type.setAccessible(true);
            for (WrappedGoal wrapped : targets.getAvailableGoals()) {
                if (wrapped.getGoal() instanceof NearestAttackableTargetGoal<?> goal && type.get(goal) == Player.class) {
                    huntsPlayers = true;
                }
                fightsBack |= wrapped.getGoal() instanceof HurtByTargetGoal;
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("target goals not readable: " + e);
        }
        helper.assertTrue(huntsPlayers, name + " does not hunt players");
        helper.assertTrue(fightsBack, name + " does not fight back");
    }

    @GameTest
    public void theThreeMonstersHaveTheirValuesAndAreHostile(GameTestHelper helper) {
        AshGuardian guardian = spawn(helper, AshGuardians.ASH_GUARDIAN, 2.5F, 2.5F);
        assertValues(helper, guardian, "Ash Guardian", 100.0, 12.0, 1.6F, 2.4F, AshGuardians.spawnEgg);
        helper.assertTrue(guardian.getAttributeValue(Attributes.ATTACK_DAMAGE) == 16.0, "Ash Guardian: strike damage");
        helper.assertTrue(guardian.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0, "Ash Guardian: knockback");
        assertHostile(helper, guardian, "the Ash Guardian");
        guardian.discard();

        FlameGhost ghost = spawn(helper, FlameGhosts.FLAME_GHOST, 2.5F, 2.5F);
        assertValues(helper, ghost, "Flame Ghost", 24.0, 2.0, 0.7F, 2.2F, FlameGhosts.spawnEgg);
        helper.assertTrue(!ghost.causeFallDamage(12.0, 1.0F, ghost.damageSources().generic())
                && ghost.getHealth() == ghost.getMaxHealth(), "Flame Ghost: takes fall damage");
        assertHostile(helper, ghost, "the Flame Ghost");
        ghost.discard();

        MagmaBeetle beetle = spawn(helper, MagmaBeetles.MAGMA_BEETLE, 2.5F, 2.5F);
        assertValues(helper, beetle, "Magma Beetle", 14.0, 4.0, 0.95F, 0.95F, MagmaBeetles.spawnEgg);
        helper.assertTrue(beetle.getAttributeValue(Attributes.MOVEMENT_SPEED) > guardian.getAttributeValue(
                Attributes.MOVEMENT_SPEED) * 2.0, "the beetle is not much faster than the guardian");
        assertHostile(helper, beetle, "the Magma Beetle");
        helper.succeed();
    }

    /** Heavy strike: nothing happens when the fist goes up; the blow lands when it comes down. */
    @GameTest
    public void ashGuardianStrikeLandsAfterTheWindUp(GameTestHelper helper) {
        AshGuardian guardian = spawn(helper, AshGuardians.ASH_GUARDIAN, 2.5F, 2.5F);
        LivingEntity husk = husk(helper, 2.5F, 4.5F);
        float before = husk.getHealth();
        helper.assertTrue(guardian.startStrike(helper.getLevel(), husk), "the strike did not start");
        helper.assertTrue(husk.getHealth() == before, "the strike hit before the fist came down");
        helper.assertTrue(!guardian.startStrike(helper.getLevel(), husk), "a second strike started during the first");
        helper.runAfterDelay(AshGuardian.STRIKE_HIT_TICK + 2, () -> {
            helper.assertTrue(husk.getHealth() <= before - 10.0F || !husk.isAlive(), "the strike did not hit hard: "
                    + before + " -> " + husk.getHealth());
            helper.succeed();
        });
    }

    /** The strike is slow on purpose: a target that has moved away when the fist comes down is not hit. */
    @GameTest
    public void ashGuardianStrikeMissesATargetThatMovedAway(GameTestHelper helper) {
        AshGuardian guardian = spawn(helper, AshGuardians.ASH_GUARDIAN, 1.5F, 1.5F);
        LivingEntity husk = husk(helper, 1.5F, 3.5F);
        float before = husk.getHealth();
        helper.assertTrue(guardian.startStrike(helper.getLevel(), husk), "the strike did not start");
        husk.setPos(husk.getX(), husk.getY(), husk.getZ() + 4.0);
        helper.runAfterDelay(AshGuardian.STRIKE_HIT_TICK + 2, () -> {
            helper.assertTrue(husk.getHealth() == before, "the strike hit a target out of reach");
            helper.succeed();
        });
    }

    @GameTest
    public void ashShockwaveHurtsAndBurnsWhatIsCloseAndPlacesNoFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AshGuardian guardian = spawn(helper, AshGuardians.ASH_GUARDIAN, 1.5F, 1.5F);
        LivingEntity near = husk(helper, 1.5F, 4.5F);
        LivingEntity far = husk(helper, 6.5F, 7.5F);
        float nearHealth = near.getHealth();
        float farHealth = far.getHealth();

        guardian.shockwaveImpact(level);

        helper.assertTrue(near.getHealth() < nearHealth, "the shockwave did not hurt the target next to the golem");
        helper.assertTrue(near.isOnFire(), "the shockwave did not set the target on fire");
        helper.assertTrue(far.getHealth() == farHealth && !far.isOnFire(), "the shockwave reached too far");
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 0, 0)),
                helper.absolutePos(new BlockPos(7, 3, 7)))) {
            helper.assertTrue(!level.getBlockState(pos).is(Blocks.FIRE), "the shockwave placed fire at " + pos);
        }
        helper.assertTrue(guardian.canShockwave(), "cannot start a shockwave");
        guardian.startShockwave();
        helper.assertTrue(guardian.isShockwaving() && !guardian.canShockwave(), "the shockwave did not start");
        guardian.stopShockwave();
        helper.assertTrue(!guardian.isShockwaving() && !guardian.canShockwave(), "no cooldown after the shockwave");
        helper.succeed();
    }

    @GameTest
    public void flameGhostShootsAFireballThatHitsItsTarget(GameTestHelper helper) {
        FlameGhost ghost = spawn(helper, FlameGhosts.FLAME_GHOST, 2.5F, 1.5F);
        LivingEntity husk = husk(helper, 2.5F, 6.5F);
        float before = husk.getHealth();
        ghost.performRangedAttack(husk, 1.0F);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(SmallFireball.class, ghost.getBoundingBox().inflate(3.0))
                .isEmpty(), "no fireball left the ghost's hand");
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < before, "the fireball has not hit"));
    }

    @GameTest
    public void magmaBeetleBitesAndClimbsLikeASpider(GameTestHelper helper) {
        MagmaBeetle beetle = spawn(helper, MagmaBeetles.MAGMA_BEETLE, 2.5F, 2.5F);
        LivingEntity husk = husk(helper, 2.5F, 3.6F);
        float before = husk.getHealth();
        helper.assertTrue(beetle.doHurtTarget(helper.getLevel(), husk), "the bite did not hit");
        helper.assertTrue(husk.getHealth() < before, "the bite did no damage");
        helper.assertTrue(beetle.getNavigation() instanceof WallClimberNavigation, "the beetle cannot path up walls");
        beetle.setClimbing(true);
        helper.assertTrue(beetle.onClimbable(), "the beetle does not climb when it runs into a wall");
        beetle.setClimbing(false);
        helper.assertTrue(!beetle.onClimbable(), "the beetle climbs in the open");
        helper.succeed();
    }
}

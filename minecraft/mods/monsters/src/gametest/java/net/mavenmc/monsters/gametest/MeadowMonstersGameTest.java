package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.blossommoth.BlossomMoth;
import net.mavenmc.monsters.blossommoth.BlossomMoths;
import net.mavenmc.monsters.forestspider.ForestSpider;
import net.mavenmc.monsters.forestspider.ForestSpiders;
import net.mavenmc.monsters.forestspider.SpiderThread;
import net.mavenmc.monsters.foreststag.ForestStag;
import net.mavenmc.monsters.foreststag.ForestStags;
import net.mavenmc.monsters.ghoststump.GhostStump;
import net.mavenmc.monsters.ghoststump.GhostStumps;
import net.mavenmc.monsters.rootbiter.RootBiter;
import net.mavenmc.monsters.rootbiter.RootBiters;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;

/** Server game tests for the Forest Stag, the Root Biter and the Blossom Moth (owner concept sheets 2026-12-13). */
public final class MeadowMonstersGameTest {

    @SuppressWarnings("unchecked")
    private static LivingEntity husk(GameTestHelper helper, float x, float z) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        return helper.spawnWithNoFreeWill(type, x, 1, z);
    }

    private static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, float x, float y, float z) {
        T mob = helper.spawnWithNoFreeWill(type, x, y, z);
        mob.setYRot(0.0F);
        mob.setYHeadRot(0.0F);
        mob.setYBodyRot(0.0F);
        return mob;
    }

    /** [hunts players on sight, fights back] read from the target goals. */
    private static boolean[] targets(Mob mob) {
        boolean[] found = new boolean[2];
        try {
            java.lang.reflect.Field field = Mob.class.getDeclaredField("targetSelector");
            field.setAccessible(true);
            GoalSelector selector = (GoalSelector) field.get(mob);
            java.lang.reflect.Field type = NearestAttackableTargetGoal.class.getDeclaredField("targetType");
            type.setAccessible(true);
            for (WrappedGoal wrapped : selector.getAvailableGoals()) {
                if (wrapped.getGoal() instanceof NearestAttackableTargetGoal<?> goal && type.get(goal) == Player.class) {
                    found[0] = true;
                }
                found[1] |= wrapped.getGoal() instanceof HurtByTargetGoal;
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("target goals not readable: " + e);
        }
        return found;
    }

    // ------------------------------------------------------------------ Forest Stag

    @GameTest
    public void forestStagIsNeutral(GameTestHelper helper) {
        ForestStag stag = spawn(helper, ForestStags.FOREST_STAG, 2.5F, 1.0F, 2.5F);
        boolean[] found = targets(stag);
        helper.assertTrue(!found[0], "the Forest Stag hunts players - it must be neutral");
        helper.assertTrue(found[1], "the Forest Stag does not fight back when provoked");
        helper.assertTrue(stag.getAttributeValue(Attributes.MAX_HEALTH) == 24.0, "max health");
        helper.assertTrue(stag.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0, "ram damage");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ForestStags.spawnEgg), ForestStags.FOREST_STAG),
                "spawn egg");
        helper.succeed();
    }

    /** The stomp hurts and throws back what stands close - but not the other stags of its group. */
    @GameTest
    public void forestStagStompKnocksBackEnemiesButNotStags(GameTestHelper helper) {
        ForestStag stag = spawn(helper, ForestStags.FOREST_STAG, 2.5F, 1.0F, 2.5F);
        ForestStag mate = spawn(helper, ForestStags.FOREST_STAG, 0.5F, 1.0F, 2.5F);
        LivingEntity husk = husk(helper, 4.5F, 2.5F);
        float before = husk.getHealth();
        float mateBefore = mate.getHealth();
        stag.stomp(helper.getLevel());
        helper.assertTrue(husk.getHealth() < before, "the stomp did not hurt the enemy");
        helper.assertTrue(husk.getDeltaMovement().x > 0.1, "the stomp did not throw the enemy away from the stag: "
                + husk.getDeltaMovement());
        helper.assertTrue(mate.getHealth() == mateBefore, "the stomp hurt another stag");
        helper.succeed();
    }

    /** Female variant (owner 2026-12-13): half of the stags, chosen at random; a little smaller. */
    @GameTest
    public void forestStagsComeAsMalesAndFemales(GameTestHelper helper) {
        boolean male = false;
        boolean female = false;
        for (int i = 0; i < 64; i++) {
            ForestStag stag = ForestStags.FOREST_STAG.create(helper.getLevel(), EntitySpawnReason.COMMAND);
            helper.assertTrue(stag != null, "Forest Stag could not be created");
            male |= !stag.isFemale();
            female |= stag.isFemale();
        }
        helper.assertTrue(male && female, "males and females are not mixed: male " + male + ", female " + female);
        ForestStag stag = spawn(helper, ForestStags.FOREST_STAG, 2.5F, 1.0F, 2.5F);
        stag.setFemale(false);
        float maleHeight = stag.getBbHeight();
        stag.setFemale(true);
        helper.assertTrue(stag.getBbHeight() < maleHeight, "the female is not smaller");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Root Biter

    private static void dirtFloor(GameTestHelper helper) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                helper.setBlock(x, 0, z, Blocks.DIRT);
            }
        }
    }

    /** A new Root Biter on diggable ground starts buried, as a tuft of grass. */
    @GameTest(maxTicks = 60)
    public void newRootBiterStartsBuried(GameTestHelper helper) {
        dirtFloor(helper);
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 2.5F, 1.0F, 2.5F);
        helper.succeedWhen(() -> helper.assertTrue(biter.phase() == RootBiter.Phase.BURIED,
                "a new Root Biter on dirt did not start buried: " + biter.phase()));
    }

    /** One without a target digs itself in after a few seconds (owner 2026-12-13: none dug in). */
    @GameTest(maxTicks = 260)
    public void idleRootBiterDigsIn(GameTestHelper helper) {
        dirtFloor(helper);
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 2.5F, 1.0F, 2.5F);
        biter.rise();                           // up and out, with nothing to hunt
        helper.runAfterDelay(RootBiter.RISE_TICKS + 5, () -> helper.assertTrue(biter.isUp(), "it did not come up"));
        helper.succeedWhen(() -> helper.assertTrue(biter.phase() == RootBiter.Phase.BURIED,
                "an idle Root Biter did not dig itself in: " + biter.phase()));
    }

    @GameTest
    public void rootBiterIsHostile(GameTestHelper helper) {
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 2.5F, 1.0F, 2.5F);
        boolean[] found = targets(biter);
        helper.assertTrue(found[0] && found[1], "the Root Biter is not hostile");
        helper.assertTrue(biter.getAttributeValue(Attributes.MAX_HEALTH) == 12.0, "max health");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(RootBiters.spawnEgg), RootBiters.ROOT_BITER),
                "spawn egg");
        helper.succeed();
    }

    /** It digs in and only its tuft sticks out (smaller hitbox); a hit makes it come up again. */
    @GameTest(maxTicks = 100)
    public void rootBiterBuriesItselfAndComesUpWhenHit(GameTestHelper helper) {
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 2.5F, 1.0F, 2.5F);
        float fullHeight = biter.getBbHeight();
        biter.dig(false);
        helper.runAfterDelay(RootBiter.DIG_TICKS + 5, () -> {
            helper.assertTrue(biter.phase() == RootBiter.Phase.BURIED, "not buried: " + biter.phase());
            helper.assertTrue(biter.getBbHeight() < fullHeight, "buried, the hitbox did not shrink to the tuft");
            biter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F);
            helper.assertTrue(biter.phase() == RootBiter.Phase.RISING, "a hit did not make it come up");
            helper.runAfterDelay(RootBiter.RISE_TICKS + 3, () -> {
                helper.assertTrue(biter.isUp() && biter.getBbHeight() == fullHeight, "it did not come all the way up");
                helper.succeed();
            });
        });
    }

    /** In a fight it dives under the earth (nothing reaches it there) and comes up close to its target. */
    @GameTest(maxTicks = 160)
    public void rootBiterTunnelsToItsTarget(GameTestHelper helper) {
        dirtFloor(helper);
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 0.5F, 1.0F, 0.5F);
        LivingEntity husk = husk(helper, 4.5F, 4.5F);
        biter.setTarget(husk);
        double before = biter.distanceTo(husk);
        biter.dig(true);
        helper.runAfterDelay(RootBiter.DIG_TICKS + 5, () -> {
            helper.assertTrue(biter.phase() == RootBiter.Phase.TUNNEL, "not tunnelling: " + biter.phase());
            float health = biter.getHealth();
            biter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 4.0F);
            helper.assertTrue(biter.getHealth() == health, "it was hurt under the earth");
        });
        helper.runAfterDelay(RootBiter.DIG_TICKS + RootBiter.TUNNEL_TICKS + 5, () -> {
            helper.assertTrue(biter.phase() == RootBiter.Phase.RISING || biter.isUp(), "it did not come up again");
            double after = biter.distanceTo(husk);
            helper.assertTrue(after < before && after <= 5.0, "it did not come up close to its target: " + before
                    + " -> " + after);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ Blossom Moth

    @GameTest
    public void blossomMothIsNeutral(GameTestHelper helper) {
        BlossomMoth moth = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 2.5F, 2.0F, 2.5F);
        boolean[] found = targets(moth);
        helper.assertTrue(!found[0], "the Blossom Moth hunts players - it must be peaceful until threatened");
        helper.assertTrue(found[1], "the Blossom Moth does not defend itself");
        helper.assertTrue(moth.getAttributeValue(Attributes.MAX_HEALTH) == 8.0, "max health");
        helper.assertTrue(moth.isNoGravity(), "the Blossom Moth does not fly");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(BlossomMoths.spawnEgg), BlossomMoths.BLOSSOM_MOTH),
                "spawn egg");
        helper.succeed();
    }

    /** The pollen cloud blinds what is close, briefly, but not the other moths. */
    @GameTest
    public void blossomMothPollenBlindsBriefly(GameTestHelper helper) {
        BlossomMoth moth = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 2.5F, 2.0F, 2.5F);
        BlossomMoth other = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 3.5F, 2.0F, 2.5F);
        LivingEntity near = husk(helper, 2.5F, 4.5F);
        LivingEntity far = husk(helper, 2.5F, 8.5F);
        moth.releasePollen(helper.getLevel());
        helper.assertTrue(near.hasEffect(MobEffects.BLINDNESS), "the pollen did not blind what was close");
        helper.assertTrue(near.getEffect(MobEffects.BLINDNESS).getDuration() <= BlossomMoth.BLINDNESS_TICKS,
                "the blindness is not brief");
        helper.assertTrue(!far.hasEffect(MobEffects.BLINDNESS), "the pollen reached too far");
        helper.assertTrue(!other.hasEffect(MobEffects.BLINDNESS), "the pollen blinded another moth");
        helper.succeed();
    }

    /** Slow like a butterfly (owner 2026-12-13: it was far too fast). */
    @GameTest
    public void blossomMothFliesSlowly(GameTestHelper helper) {
        BlossomMoth moth = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 2.5F, 2.0F, 2.5F);
        helper.assertTrue(moth.getAttributeValue(Attributes.FLYING_SPEED) <= 0.15, "the moth flies too fast");
        helper.succeed();
    }

    /** It flies to a flower and hangs still above it (owner 2026-12-13: no spinning, no rushing about). */
    @GameTest(maxTicks = 600)
    public void blossomMothHangsStillAboveAFlower(GameTestHelper helper) {
        helper.setBlock(5, 0, 5, Blocks.GRASS_BLOCK);
        helper.setBlock(5, 1, 5, Blocks.DANDELION);
        BlossomMoth moth = helper.spawn(BlossomMoths.BLOSSOM_MOTH, 1.5F, 2.5F, 1.5F);
        BlockPos flower = helper.absolutePos(new BlockPos(5, 1, 5));
        float[] yaw = new float[1];
        int[] still = new int[1];
        helper.onEachTick(() -> {
            double dx = moth.getX() - (flower.getX() + 0.5);
            double dz = moth.getZ() - (flower.getZ() + 0.5);
            double dy = moth.getY() - flower.getY();
            boolean above = dx * dx + dz * dz < 0.7 * 0.7 && dy > 0.3 && dy < 1.3;
            boolean calm = moth.getDeltaMovement().length() < 0.05 && Math.abs(moth.getYRot() - yaw[0]) < 1.0F;
            still[0] = above && calm ? still[0] + 1 : 0;
            yaw[0] = moth.getYRot();
        });
        helper.succeedWhen(() -> helper.assertTrue(still[0] >= 40, "the moth does not hang still above the flower"));
    }

    /** It does not hunt for long (owner 2026-12-13): after 1 to 3 dives it leaves its attacker alone. */
    @GameTest
    public void blossomMothGivesUpAfterAFewDives(GameTestHelper helper) {
        BlossomMoth moth = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 2.5F, 2.0F, 2.5F);
        LivingEntity husk = husk(helper, 2.5F, 5.5F);
        moth.setTarget(husk);
        int dives = moth.divesLeft();
        helper.assertTrue(dives >= 1 && dives <= 3, "dives before it gives up: " + dives);
        for (int i = 0; i < dives; i++) {
            helper.assertTrue(moth.getTarget() == husk, "it gave up too early");
            moth.diveDone();
        }
        helper.assertTrue(moth.getTarget() == null, "it does not give up after " + dives + " dives");
        helper.succeed();
    }

    /** Now and then it settles on a tree trunk nearby (owner 2026-12-13). */
    @GameTest(maxTicks = 1400)
    public void blossomMothRestsOnATrunk(GameTestHelper helper) {
        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 7; z++) {
                helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
            }
        }
        for (int y = 1; y <= 4; y++) {
            helper.setBlock(5, y, 5, Blocks.OAK_LOG);
        }
        BlossomMoth moth = helper.spawn(BlossomMoths.BLOSSOM_MOTH, 2.5F, 2.5F, 2.5F);
        helper.succeedWhen(() -> helper.assertTrue(moth.isClinging(), "the moth did not settle on the trunk"));
    }

    // ------------------------------------------------------------------ Forest Spider

    @GameTest
    public void forestSpiderIsAVanillaSpider(GameTestHelper helper) {
        ForestSpider spider = spawn(helper, ForestSpiders.FOREST_SPIDER, 2.5F, 1.0F, 2.5F);
        helper.assertTrue(spider instanceof net.minecraft.world.entity.monster.spider.Spider,
                "the Forest Spider is not a spider");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ForestSpiders.spawnEgg), ForestSpiders.FOREST_SPIDER),
                "spawn egg");
        helper.succeed();
    }

    /** It runs after its target instead of leaping (owner 2026-12-13), and its bite does not slow. */
    @GameTest
    public void forestSpiderRunsAndItsBiteDoesNotSlow(GameTestHelper helper) {
        ForestSpider spider = helper.spawn(ForestSpiders.FOREST_SPIDER, 2.5F, 1.0F, 2.5F);
        try {
            java.lang.reflect.Field field = Mob.class.getDeclaredField("goalSelector");
            field.setAccessible(true);
            GoalSelector selector = (GoalSelector) field.get(spider);
            boolean leaps = selector.getAvailableGoals().stream()
                    .anyMatch(w -> w.getGoal() instanceof net.minecraft.world.entity.ai.goal.LeapAtTargetGoal);
            helper.assertTrue(!leaps, "the Forest Spider still leaps at its target");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("goals not readable: " + e);
        }
        LivingEntity husk = husk(helper, 3.5F, 2.5F);
        spider.doHurtTarget(helper.getLevel(), husk);
        helper.assertTrue(!husk.hasEffect(MobEffects.SLOWNESS), "the bite slows - only the thread may");
        helper.succeed();
    }

    /** Falling, it lets itself down on a thread and lands unhurt (owner 2026-12-13: it died from falls). */
    @GameTest(maxTicks = 200)
    public void forestSpiderAbseilsInsteadOfFalling(GameTestHelper helper) {
        ForestSpider spider = spawn(helper, ForestSpiders.FOREST_SPIDER, 2.5F, 7.0F, 2.5F);
        boolean[] seen = new boolean[1];
        helper.onEachTick(() -> seen[0] |= spider.isAbseiling());
        helper.succeedWhen(() -> {
            helper.assertTrue(spider.onGround(), "still in the air");
            helper.assertTrue(seen[0], "it fell without abseiling");
            helper.assertTrue(spider.getHealth() == spider.getMaxHealth(), "it was hurt by the fall");
        });
    }

    /** The spider thread flies at its target, hurts a little and slows. */
    @GameTest
    public void forestSpiderThreadSlows(GameTestHelper helper) {
        ForestSpider spider = spawn(helper, ForestSpiders.FOREST_SPIDER, 2.5F, 1.0F, 0.5F);
        LivingEntity husk = husk(helper, 2.5F, 6.5F);
        float before = husk.getHealth();
        spider.shootThread(husk);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(SpiderThread.class, spider.getBoundingBox().inflate(3.0))
                .isEmpty(), "no thread was shot");
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < before, "the thread has not hit");
            helper.assertTrue(husk.hasEffect(MobEffects.SLOWNESS), "the thread did not slow its target");
        });
    }

    // ------------------------------------------------------------------ Ghost Stump

    @GameTest
    public void ghostStumpIsHostileAndHasItsValues(GameTestHelper helper) {
        GhostStump stump = spawn(helper, GhostStumps.GHOST_STUMP, 2.5F, 1.0F, 2.5F);
        boolean[] found = targets(stump);
        helper.assertTrue(found[0] && found[1], "the Ghost Stump does not hunt (at night) and fight back");
        helper.assertTrue(stump.getAttributeValue(Attributes.MAX_HEALTH) == 30.0, "max health");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(GhostStumps.spawnEgg), GhostStumps.GHOST_STUMP),
                "spawn egg");
        helper.succeed();
    }

    /** Woken by a hit (owner 2026-12-13): it stays awake and after its attacker, not only for the first seconds. */
    @GameTest(maxTicks = 200)
    public void ghostStumpStaysAwakeWhileItFights(GameTestHelper helper) {
        GhostStump stump = spawn(helper, GhostStumps.GHOST_STUMP, 2.5F, 1.0F, 1.5F);
        LivingEntity husk = husk(helper, 2.5F, 4.5F);
        stump.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 1.0F);
        helper.assertTrue(stump.isAwake(), "a hit did not wake it");
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(stump.isAwake(), "it fell asleep again while it was fighting");
            helper.assertTrue(stump.getTarget() == husk, "it gave up on whoever woke it");
            helper.succeed();
        });
    }

    /** It gives up on whoever woke it when they stay far away for 10 s (owner 2026-12-13). */
    @GameTest(maxTicks = 300)
    public void ghostStumpGivesUpWhenItsAttackerStaysAway(GameTestHelper helper) {
        GhostStump stump = spawn(helper, GhostStumps.GHOST_STUMP, 2.5F, 1.0F, 1.5F);
        LivingEntity husk = husk(helper, 2.5F, 4.5F);
        stump.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 1.0F);
        husk.setPos(husk.getX() + 16.0, husk.getY(), husk.getZ());
        helper.runAfterDelay(GhostStump.LOSE_TICKS + 40, () -> {
            helper.assertTrue(stump.getTarget() == null, "it still hunts an attacker that stayed far away");
            helper.succeed();
        });
    }

    /** It is wood: fire hurts it more than other damage. */
    @GameTest
    public void ghostStumpBurnsEasily(GameTestHelper helper) {
        GhostStump plain = spawn(helper, GhostStumps.GHOST_STUMP, 1.5F, 1.0F, 1.5F);
        GhostStump burnt = spawn(helper, GhostStumps.GHOST_STUMP, 4.5F, 1.0F, 1.5F);
        float before = burnt.getHealth();
        float plainBefore = plain.getHealth();
        burnt.hurtServer(helper.getLevel(), helper.getLevel().damageSources().onFire(), 2.0F);
        plain.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 2.0F);
        helper.assertTrue(before - burnt.getHealth() > plainBefore - plain.getHealth(),
                "fire does not hurt it more: fire " + (before - burnt.getHealth()) + ", magic "
                        + (plainBefore - plain.getHealth()));
        helper.succeed();
    }
}

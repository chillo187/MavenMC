package net.mavenmc.monsters.gametest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.monsters.ashguardian.AshGuardian;
import net.mavenmc.monsters.ashguardian.AshGuardians;
import net.mavenmc.monsters.blossommoth.BlossomMoth;
import net.mavenmc.monsters.blossommoth.BlossomMoths;
import net.mavenmc.monsters.carnivorousplant.CarnivorousPlant;
import net.mavenmc.monsters.carnivorousplant.CarnivorousPlants;
import net.mavenmc.monsters.dryad.Dryad;
import net.mavenmc.monsters.dryad.Dryads;
import net.mavenmc.monsters.elderent.ElderEnt;
import net.mavenmc.monsters.elderent.ElderEnts;
import net.mavenmc.monsters.elderent.GraspingRoots;
import net.mavenmc.monsters.flameghost.FlameGhost;
import net.mavenmc.monsters.flameghost.FlameGhosts;
import net.mavenmc.monsters.forestspider.ForestSpider;
import net.mavenmc.monsters.forestspider.ForestSpiders;
import net.mavenmc.monsters.foreststag.ForestStag;
import net.mavenmc.monsters.foreststag.ForestStags;
import net.mavenmc.monsters.frilllizard.FrillLizard;
import net.mavenmc.monsters.frilllizard.FrillLizards;
import net.mavenmc.monsters.ghoststump.GhostStump;
import net.mavenmc.monsters.ghoststump.GhostStumps;
import net.mavenmc.monsters.lanternslime.LanternSlime;
import net.mavenmc.monsters.lanternslime.LanternSlimes;
import net.mavenmc.monsters.magmabeetle.MagmaBeetle;
import net.mavenmc.monsters.magmabeetle.MagmaBeetles;
import net.mavenmc.monsters.magmamonitor.MagmaMonitor;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;
import net.mavenmc.monsters.mudblaze.MudBlaze;
import net.mavenmc.monsters.mudblaze.MudBlazes;
import net.mavenmc.monsters.nagaqueen.NagaQueen;
import net.mavenmc.monsters.nagaqueen.NagaQueens;
import net.mavenmc.monsters.rootbiter.RootBiter;
import net.mavenmc.monsters.rootbiter.RootBiters;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client enters a world and looks at a Magma Monitor (no AI) from the side, the front and
 * at three quarters, during a bite, during the fire breath and at night (glow layer), then at the Ash Guardian, the
 * Flame Ghost and the Magma Beetle (turnaround, attacks, night glow). The screenshots are also written
 * into the log as base64 so the model, textures, animations and particles can be checked without CI artifacts.
 */
public final class TrueMonstersClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_monsters/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!FabricLoader.getInstance().isModLoaded("true_monsters")) {
            throw new AssertionError("true_monsters is not loaded");
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                command(server, "time set 6000");
                BlockPos pos = player.blockPosition().south(4);
                MagmaMonitor monitor = MagmaMonitors.MAGMA_MONITOR.create(player.level(), EntitySpawnReason.COMMAND);
                if (monitor == null) {
                    throw new AssertionError("Magma Monitor could not be created");
                }
                monitor.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                monitor.setNoAi(true);
                face(monitor, 90.0F);
                player.level().addFreshEntity(monitor);
            });
            context.runOnClient(client -> {
                client.player.setYRot(0.0F);
                client.player.setXRot(18.0F);
            });
            context.waitTicks(40);
            dump(context, "magma-monitor-side");

            turn(world, 180.0F);
            context.waitTicks(10);
            dump(context, "magma-monitor-front");

            turn(world, 135.0F);
            context.waitTicks(10);
            dump(context, "magma-monitor-three-quarter");

            turn(world, 225.0F);
            context.waitTicks(10);
            dump(context, "magma-monitor-three-quarter-other");

            turn(world, 0.0F);
            context.waitTicks(10);
            dump(context, "magma-monitor-back");

            turn(world, 90.0F);
            context.waitTicks(5);
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(monitor(server),
                    MagmaMonitor.EVENT_BITE));
            context.waitTicks(3);
            dump(context, "magma-monitor-bite-windup");
            context.waitTicks(5);
            dump(context, "magma-monitor-bite-snap");

            context.waitTicks(20);
            world.getServer().runOnServer(server -> monitor(server).startFireBreath());
            context.waitTicks(22);
            dump(context, "magma-monitor-fire-breath");
            boolean breathing = context.computeOnClient(client -> client.level.getEntitiesOfClass(MagmaMonitor.class,
                    client.player.getBoundingBox().inflate(16)).stream().anyMatch(MagmaMonitor::isBreathingFire));
            world.getServer().runOnServer(server -> monitor(server).stopFireBreath());

            // Walk animation (owner feedback 2026-12-13): the monitor (no AI) is pushed along its facing, so the client
            // plays the walk cycle from the movement.
            turn(world, 90.0F);
            world.getServer().runOnServer(server -> monitor(server).setPos(monitor(server).position().add(1.2, 0, 0)));
            context.waitTicks(5);
            for (int i = 0; i < 24; i++) {
                world.getServer().runOnServer(server -> {
                    MagmaMonitor walker = monitor(server);
                    walker.setPos(walker.position().add(-0.1, 0, 0));
                });
                context.waitTicks(1);
                if (i == 10 || i == 13 || i == 16) {
                    dump(context, "magma-monitor-walk-" + i);
                }
            }
            float walkSpeed = context.computeOnClient(client -> client.level.getEntitiesOfClass(MagmaMonitor.class,
                    client.player.getBoundingBox().inflate(16)).getFirst().walkAnimation.speed());
            LOGGER.info("[client-gametest] walk animation speed while moving: {}", walkSpeed);

            world.getServer().runOnServer(server -> command(server, "time set 18000"));
            turn(world, 135.0F);
            context.waitTicks(30);
            dump(context, "magma-monitor-night-glow");
            if (!breathing) {
                throw new AssertionError("the client did not see the fire breath state");
            }

            // The three monsters of 2026-12-13: turnaround in daylight, their attacks, then all three at night.
            world.getServer().runOnServer(server -> command(server, "time set 6000"));
            show(context, world, "ash-guardian", AshGuardians.ASH_GUARDIAN, 5);
            world.getServer().runOnServer(server -> {
                AshGuardian guardian = (AshGuardian) mob(server);
                guardian.startStrike(server.overworld(), server.getPlayerList().getPlayers().getFirst());
            });
            context.waitTicks(7);
            dump(context, "ash-guardian-strike");
            context.waitTicks(30);
            world.getServer().runOnServer(server -> ((AshGuardian) mob(server)).startShockwave());
            context.waitTicks(19);
            dump(context, "ash-guardian-shockwave");
            boolean shockwave = context.computeOnClient(client -> client.level.getEntitiesOfClass(AshGuardian.class,
                    client.player.getBoundingBox().inflate(16)).stream().anyMatch(AshGuardian::isShockwaving));
            world.getServer().runOnServer(server -> ((AshGuardian) mob(server)).stopShockwave());

            show(context, world, "flame-ghost", FlameGhosts.FLAME_GHOST, 4);
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(mob(server),
                    FlameGhost.EVENT_SHOOT));
            context.waitTicks(4);
            dump(context, "flame-ghost-shoot");

            show(context, world, "magma-beetle", MagmaBeetles.MAGMA_BEETLE, 3);
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(mob(server),
                    MagmaBeetle.EVENT_BITE));
            context.waitTicks(3);
            dump(context, "magma-beetle-bite");
            context.runOnClient(client -> client.player.setXRot(55.0F));
            world.getServer().runOnServer(server -> mob(server).setPos(mob(server).position().add(0, 0, -1.2)));
            context.waitTicks(10);
            dump(context, "magma-beetle-from-above");
            context.runOnClient(client -> client.player.setXRot(18.0F));

            world.getServer().runOnServer(server -> {
                command(server, "time set 18000");
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                mob(server).discard();
                place(player, AshGuardians.ASH_GUARDIAN, 6, -2.5, 150.0F);
                place(player, FlameGhosts.FLAME_GHOST, 5, 0.5, 180.0F);
                place(player, MagmaBeetles.MAGMA_BEETLE, 4, 2.5, 210.0F);
            });
            context.waitTicks(30);
            dump(context, "three-monsters-night-glow");
            if (!shockwave) {
                throw new AssertionError("the client did not see the shockwave state");
            }

            // The Mud Blaze (2026-12-13): turnaround, charging (mud crumbles), a mud ball in flight.
            world.getServer().runOnServer(server -> command(server, "time set 6000"));
            show(context, world, "mud-blaze", MudBlazes.MUD_BLAZE, 4);
            // Both flower variants (owner 2026-12-13): the poppy, then the dandelion further right.
            world.getServer().runOnServer(server -> {
                ((MudBlaze) mob(server)).setFlower(MudBlaze.Flower.POPPY);
                face(mob(server), 180.0F);
            });
            context.waitTicks(10);
            dump(context, "mud-blaze-poppy");
            world.getServer().runOnServer(server -> ((MudBlaze) mob(server)).setFlower(MudBlaze.Flower.DANDELION));
            context.waitTicks(10);
            dump(context, "mud-blaze-dandelion");
            world.getServer().runOnServer(server -> face(mob(server), 135.0F));
            context.waitTicks(10);
            dump(context, "mud-blaze-dandelion-three-quarter");
            world.getServer().runOnServer(server -> ((MudBlaze) mob(server)).setCharged(true));
            context.waitTicks(20);
            dump(context, "mud-blaze-charged");
            world.getServer().runOnServer(server -> {
                MudBlaze blaze = (MudBlaze) mob(server);
                blaze.setCharged(false);
                face(blaze, 180.0F);
                blaze.throwMudBall(server.getPlayerList().getPlayers().getFirst());
            });
            context.waitTicks(4);
            dump(context, "mud-blaze-throw");

            // The Lantern Slimes (2026-12-13): a swarm of three floating at different heights, by day and by night
            // (their own light on the ground around them).
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                for (Mob old : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24))) {
                    old.discard();
                }
                float[][] spots = {{-1.3F, 0.9F, 0.0F}, {0.4F, 1.5F, 0.7F}, {1.4F, 1.1F, -0.4F}};
                for (float[] spot : spots) {
                    BlockPos pos = player.blockPosition().south(4);
                    LanternSlime slime = LanternSlimes.LANTERN_SLIME.create(player.level(), EntitySpawnReason.COMMAND);
                    if (slime == null) {
                        throw new AssertionError("Lantern Slime could not be created");
                    }
                    slime.setPos(pos.getX() + 0.5 + spot[0], pos.getY() + spot[1], pos.getZ() + 0.5 + spot[2]);
                    slime.setNoAi(true);
                    face(slime, 160.0F + spot[0] * 20.0F);
                    player.level().addFreshEntity(slime);
                }
            });
            context.runOnClient(client -> client.player.setXRot(8.0F));
            context.waitTicks(30);
            dump(context, "lantern-slimes-day");
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(mob(server),
                    LanternSlime.EVENT_BUMP));
            context.waitTicks(3);
            dump(context, "lantern-slimes-bump");
            world.getServer().runOnServer(server -> command(server, "time set 18000"));
            context.waitTicks(40);
            dump(context, "lantern-slimes-night");
            boolean lit = world.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                return player.level().getEntitiesOfClass(LanternSlime.class, player.getBoundingBox().inflate(16))
                        .stream().allMatch(slime -> slime.lightPos() != null);
            });
            if (!lit) {
                throw new AssertionError("a Lantern Slime gives no light");
            }

            // The Forest Stag (concept sheet 2026-12-13): turnaround, grazing, the stomp, charging with lowered antlers.
            world.getServer().runOnServer(server -> command(server, "time set 6000"));
            context.runOnClient(client -> client.player.setXRot(10.0F));
            show(context, world, "forest-stag", ForestStags.FOREST_STAG, 5);
            world.getServer().runOnServer(server -> {
                face(mob(server), 90.0F);
                server.overworld().broadcastEntityEvent(mob(server), ForestStag.EVENT_GRAZE);
            });
            context.waitTicks(25);
            dump(context, "forest-stag-graze");
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(mob(server),
                    ForestStag.EVENT_STOMP));
            context.waitTicks(8);
            dump(context, "forest-stag-stomp");
            world.getServer().runOnServer(server -> ((ForestStag) mob(server)).setCharging(true));
            context.waitTicks(25);
            dump(context, "forest-stag-charge");
            // The female (owner 2026-12-13): very short antlers, a little smaller.
            world.getServer().runOnServer(server -> {
                ForestStag stag = (ForestStag) mob(server);
                stag.setCharging(false);
                stag.setFemale(true);
                face(stag, 135.0F);
            });
            context.waitTicks(15);
            dump(context, "forest-stag-female");
            world.getServer().runOnServer(server -> face(mob(server), 90.0F));
            context.waitTicks(10);
            dump(context, "forest-stag-female-side");

            // The Root Biter (concept sheet 2026-12-13): turnaround, buried as a tuft of grass, rising, biting.
            context.runOnClient(client -> client.player.setXRot(22.0F));
            show(context, world, "root-biter", RootBiters.ROOT_BITER, 3);
            world.getServer().runOnServer(server -> ((RootBiter) mob(server)).dig(false));
            context.waitTicks(RootBiter.DIG_TICKS + 10);
            dump(context, "root-biter-buried");
            boolean buried = world.getServer().computeOnServer(server -> ((RootBiter) mob(server)).phase()
                    == RootBiter.Phase.BURIED);
            if (!buried) {
                throw new AssertionError("the Root Biter did not bury itself");
            }
            world.getServer().runOnServer(server -> ((RootBiter) mob(server)).rise());
            context.waitTicks(7);
            dump(context, "root-biter-rising");
            context.waitTicks(RootBiter.RISE_TICKS);
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(mob(server),
                    RootBiter.EVENT_BITE));
            context.waitTicks(4);
            dump(context, "root-biter-bite");

            // The Blossom Moth (concept sheet 2026-12-13): turnaround in flight, the pollen cloud, the dive.
            context.runOnClient(client -> client.player.setXRot(20.0F));
            show(context, world, "blossom-moth", BlossomMoths.BLOSSOM_MOTH, 3);
            world.getServer().runOnServer(server -> {
                Mob moth = mob(server);
                moth.setPos(moth.getX(), moth.getY() + 1.0, moth.getZ());
                face(moth, 180.0F);
            });
            context.waitTicks(10);
            dump(context, "blossom-moth-flying");
            world.getServer().runOnServer(server -> {
                BlossomMoth moth = (BlossomMoth) mob(server);
                server.overworld().broadcastEntityEvent(moth, BlossomMoth.EVENT_POLLEN);
                moth.releasePollen(server.overworld());
            });
            context.waitTicks(5);
            dump(context, "blossom-moth-pollen");
            world.getServer().runOnServer(server -> {
                face(mob(server), 90.0F);
                server.overworld().broadcastEntityEvent(mob(server), BlossomMoth.EVENT_DIVE);
            });
            context.waitTicks(6);
            dump(context, "blossom-moth-dive");
            // Resting on a trunk (owner 2026-12-13): upright against an oak log, wings slowly moving.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BlockPos log = player.blockPosition().south(4).west(1);
                for (int y = 0; y < 4; y++) {
                    player.level().setBlock(log.above(y), net.minecraft.world.level.block.Blocks.OAK_LOG
                            .defaultBlockState(), 3);
                }
                BlossomMoth moth = (BlossomMoth) mob(server);
                moth.setPos(log.getX() + 1.46, log.getY() + 1.5, log.getZ() + 0.5);
                face(moth, 90.0F);
                moth.setClinging(true);
            });
            context.runOnClient(client -> client.player.setXRot(12.0F));
            context.waitTicks(15);
            dump(context, "blossom-moth-resting");
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BlockPos log = player.blockPosition().south(4).west(1);
                for (int y = 0; y < 4; y++) {
                    player.level().setBlock(log.above(y), net.minecraft.world.level.block.Blocks.AIR
                            .defaultBlockState(), 3);
                }
            });

            // The Forest Spider (concept sheet 2026-12-13): turnaround, the thread, a bite, glowing eyes at night.
            context.runOnClient(client -> client.player.setXRot(15.0F));
            show(context, world, "forest-spider", ForestSpiders.FOREST_SPIDER, 4);
            world.getServer().runOnServer(server -> {
                face(mob(server), 180.0F);
                server.overworld().broadcastEntityEvent(mob(server), ForestSpider.EVENT_SHOOT);
            });
            context.waitTicks(5);
            dump(context, "forest-spider-shoot");
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(mob(server),
                    ForestSpider.EVENT_BITE));
            context.waitTicks(3);
            dump(context, "forest-spider-bite");
            world.getServer().runOnServer(server -> command(server, "time set 18000"));
            context.waitTicks(30);
            dump(context, "forest-spider-night");
            // Up a wall (owner 2026-12-13: it walks up walls, not like a lift): with its AI on, the spider climbs a
            // stone wall towards a husk standing on top of it.
            world.getServer().runOnServer(server -> {
                command(server, "time set 6000");
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BlockPos base = player.blockPosition().south(5).west(3);
                for (int y = 0; y < 4; y++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        player.level().setBlock(base.above(y).south(dz), net.minecraft.world.level.block.Blocks.STONE
                                .defaultBlockState(), 3);
                    }
                }
                @SuppressWarnings("unchecked")
                EntityType<Mob> huskType = (EntityType<Mob>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getValue(net.minecraft.resources.Identifier.withDefaultNamespace("husk"));
                Mob husk = huskType.create(player.level(), EntitySpawnReason.COMMAND);
                husk.setPos(base.getX() + 0.5, base.getY() + 4, base.getZ() + 0.5);
                husk.setNoAi(true);
                player.level().addFreshEntity(husk);
                ForestSpider spider = (ForestSpider) player.level().getEntitiesOfClass(ForestSpider.class,
                        player.getBoundingBox().inflate(24)).getFirst();
                spider.setPos(base.getX() + 3.5, base.getY(), base.getZ() + 0.5);
                spider.setNoAi(false);
                spider.setTarget(husk);
            });
            context.runOnClient(client -> client.player.setXRot(5.0F));
            context.waitTicks(30);
            dump(context, "forest-spider-climbing-a");
            context.waitTicks(8);
            dump(context, "forest-spider-climbing");
            context.waitTicks(8);
            dump(context, "forest-spider-climbing-c");
            // Abseiling (owner 2026-12-13): high in the air with nothing to hold on to, it lets itself down on a thread.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                ForestSpider spider = player.level().getEntitiesOfClass(ForestSpider.class,
                        player.getBoundingBox().inflate(24)).getFirst();
                spider.setTarget(null);
                BlockPos at = player.blockPosition().south(5);
                spider.setPos(at.getX() + 0.5, at.getY() + 6.0, at.getZ() + 0.5);
                face(spider, 160.0F);
            });
            context.runOnClient(client -> client.player.setXRot(-25.0F));
            context.waitTicks(22);
            dump(context, "forest-spider-abseil");
            boolean abseiling = world.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                return player.level().getEntitiesOfClass(ForestSpider.class, player.getBoundingBox().inflate(24))
                        .getFirst().isAbseiling();
            });
            if (!abseiling) {
                throw new AssertionError("the Forest Spider does not abseil when it falls");
            }
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                for (Mob old : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24))) {
                    old.discard();
                }
                BlockPos base = player.blockPosition().south(5).west(3);
                for (int y = 0; y < 4; y++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        player.level().setBlock(base.above(y).south(dz), net.minecraft.world.level.block.Blocks.AIR
                                .defaultBlockState(), 3);
                    }
                }
            });

            // The Ghost Stump (concept sheet 2026-12-13): turnaround (asleep by day), awake at night, its branch swing.
            world.getServer().runOnServer(server -> command(server, "time set 6000"));
            context.runOnClient(client -> client.player.setXRot(10.0F));
            show(context, world, "ghost-stump", GhostStumps.GHOST_STUMP, 4);
            world.getServer().runOnServer(server -> face(mob(server), 150.0F));
            context.waitTicks(10);
            dump(context, "ghost-stump-sitting");
            world.getServer().runOnServer(server -> {
                face(mob(server), 180.0F);
                ((GhostStump) mob(server)).setAwake(true);
                command(server, "time set 18000");
            });
            context.waitTicks(30);
            dump(context, "ghost-stump-awake-night");
            world.getServer().runOnServer(server -> {
                command(server, "time set 6000");
                server.overworld().broadcastEntityEvent(mob(server), GhostStump.EVENT_SWING);
            });
            context.waitTicks(5);
            dump(context, "ghost-stump-swing");

            // The Dryad (concept sheet 2026-12-13): turnaround, the archer drawing her bow (like a skeleton), the
            // swordswoman with arms raised (like a wither skeleton).
            show(context, world, "dryad", Dryads.DRYAD, 4);
            world.getServer().runOnServer(server -> {
                Dryad dryad = (Dryad) mob(server);
                face(dryad, 160.0F);
                dryad.setArcher(true);
                dryad.setAggressive(true);
            });
            context.waitTicks(10);
            dump(context, "dryad-archer-aiming");
            world.getServer().runOnServer(server -> {
                Dryad dryad = (Dryad) mob(server);
                face(dryad, 200.0F);
                dryad.setArcher(false);
                dryad.setAggressive(true);
            });
            context.waitTicks(10);
            dump(context, "dryad-sword");

            // The Carnivorous Plant (concept sheet 2026-12-13): turnaround, rearing back, snapping forward.
            show(context, world, "carnivorous-plant", CarnivorousPlants.CARNIVOROUS_PLANT, 5);
            world.getServer().runOnServer(server -> face(mob(server), 90.0F));
            context.waitTicks(10);
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(mob(server),
                    CarnivorousPlant.EVENT_SNAP));
            context.waitTicks(9);
            dump(context, "carnivorous-plant-windup");
            context.waitTicks(4);
            dump(context, "carnivorous-plant-snap");

            // The Frill Lizard (concept sheet 2026-12-13): turnaround (standing: neck up, fan open), saddled, running
            // (neck flat, fan folded), spitting, burying itself.
            show(context, world, "frill-lizard", FrillLizards.FRILL_LIZARD, 7);
            world.getServer().runOnServer(server -> {
                FrillLizard lizard = (FrillLizard) mob(server);
                lizard.setSaddle(true);
                face(lizard, 120.0F);
            });
            context.waitTicks(10);
            dump(context, "frill-lizard-saddled");
            world.getServer().runOnServer(server -> {
                FrillLizard lizard = (FrillLizard) mob(server);
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                lizard.tame(player);
                lizard.setPos(lizard.getX() + 6.0, lizard.getY(), lizard.getZ());
                lizard.setNoAi(false);              // a mob without AI never lands, so it can only path a moment later
            });
            context.waitTicks(4);
            world.getServer().runOnServer(server -> {
                FrillLizard lizard = (FrillLizard) mob(server);
                if (!lizard.getNavigation().moveTo(lizard.getX() - 12.0, lizard.getY(), lizard.getZ(), 2.0)) {
                    throw new AssertionError("the Frill Lizard found no path to run along");
                }
            });
            context.waitTicks(9);
            dump(context, "frill-lizard-running");
            world.getServer().runOnServer(server -> {
                FrillLizard lizard = (FrillLizard) mob(server);
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                lizard.setNoAi(true);
                lizard.setPos(player.getX(), player.getY(), player.getZ() + 7.0);
                face(lizard, 150.0F);
                server.overworld().broadcastEntityEvent(lizard, FrillLizard.EVENT_SPIT);
            });
            context.waitTicks(6);
            dump(context, "frill-lizard-spit");
            world.getServer().runOnServer(server -> ((FrillLizard) mob(server)).startBurrow(FrillLizard.BURROW_GROUND));
            context.waitTicks(16);
            dump(context, "frill-lizard-burrowing");

            // The Elder Ent (boss, concept sheet 2026-12-13): turnaround, roaring, a root strike, grasping roots.
            show(context, world, "elder-ent", ElderEnts.ELDER_ENT, 12);
            world.getServer().runOnServer(server -> {
                ElderEnt ent = ent(server);
                face(ent, 180.0F);
                ent.roar();
            });
            context.waitTicks(8);
            dump(context, "elder-ent-roar");
            world.getServer().runOnServer(server -> {
                ElderEnt ent = ent(server);
                face(ent, 150.0F);
                server.overworld().broadcastEntityEvent(ent, (byte) (ElderEnt.EVENT_SLAM + 3));
            });
            context.waitTicks(8);
            dump(context, "elder-ent-root-lifted");
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                for (Mob old : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24))) {
                    old.discard();
                }
                GraspingRoots roots = new GraspingRoots(ElderEnts.GRASPING_ROOTS, player.level());
                BlockPos at = player.blockPosition().south(4);
                roots.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                player.level().addFreshEntity(roots);
            });
            context.waitTicks(12);
            dump(context, "grasping-roots");

            // The Naga Queen (boss, concept sheet 2026-12-13): her head and fore-body with the body behind her,
            // hissing and biting.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                for (Mob old : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24))) {
                    old.discard();
                }
                place(player, NagaQueens.NAGA_QUEEN, 9, 0.0, 120.0F);
            });
            context.waitTicks(25);
            dump(context, "naga-queen-three-quarter");
            for (float[] view : new float[][] {{180.0F, 0}, {90.0F, 1}, {0.0F, 2}}) {
                world.getServer().runOnServer(server -> face(naga(server), view[0]));
                context.waitTicks(14);
                dump(context, "naga-queen" + new String[] {"-front", "-side", "-back"}[(int) view[1]]);
            }
            world.getServer().runOnServer(server -> {
                NagaQueen naga = naga(server);
                face(naga, 160.0F);
                naga.hiss();
            });
            context.waitTicks(6);
            dump(context, "naga-queen-hiss");
            world.getServer().runOnServer(server -> server.overworld().broadcastEntityEvent(naga(server),
                    NagaQueen.EVENT_BITE));
            context.waitTicks(4);
            dump(context, "naga-queen-bite");
        }
        LOGGER.info("[client-gametest] True Monsters: all monsters rendered (turnaround, attacks, glow, light)");
    }

    /** Replaces the monster in front of the player and takes the turnaround shots of the new one. */
    private static void show(ClientGameTestContext context, TestSingleplayerContext world, String name,
            EntityType<? extends Mob> type, int distance) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            for (Mob old : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24))) {
                old.discard();
            }
            place(player, type, distance, 0.0, 135.0F);
        });
        context.waitTicks(25);
        dump(context, name + "-three-quarter");
        for (float[] view : new float[][] {{180.0F, 0}, {90.0F, 1}, {0.0F, 2}}) {
            world.getServer().runOnServer(server -> face(mob(server), view[0]));
            context.waitTicks(14);
            dump(context, name + new String[] {"-front", "-side", "-back"}[(int) view[1]]);
        }
        world.getServer().runOnServer(server -> face(mob(server), 135.0F));
        context.waitTicks(14);
    }

    private static void place(ServerPlayer player, EntityType<? extends Mob> type, int distance, double sideways,
            float yaw) {
        BlockPos pos = player.blockPosition().south(distance);
        Mob mob = type.create(player.level(), EntitySpawnReason.COMMAND);
        if (mob == null) {
            throw new AssertionError(type + " could not be created");
        }
        mob.setPos(pos.getX() + 0.5 + sideways, pos.getY(), pos.getZ() + 0.5);
        mob.setNoAi(true);
        if (mob instanceof ForestStag stag) {
            stag.setFemale(false);              // the turnaround shows the male; the female gets her own shots
        }
        face(mob, yaw);
        player.level().addFreshEntity(mob);
    }

    /** The monster the test is showing (the only mob near the player). */
    private static Mob mob(net.minecraft.server.MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24)).getFirst();
    }

    private static ElderEnt ent(net.minecraft.server.MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        return player.level().getEntitiesOfClass(ElderEnt.class, player.getBoundingBox().inflate(24)).getFirst();
    }

    private static NagaQueen naga(net.minecraft.server.MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        return player.level().getEntitiesOfClass(NagaQueen.class, player.getBoundingBox().inflate(24)).getFirst();
    }

    private static MagmaMonitor monitor(net.minecraft.server.MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        return player.level().getEntitiesOfClass(MagmaMonitor.class, player.getBoundingBox().inflate(16)).getFirst();
    }

    private static void command(net.minecraft.server.MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
    }

    private static void turn(TestSingleplayerContext world, float yaw) {
        world.getServer().runOnServer(server -> face(monitor(server), yaw));
    }

    private static void face(Mob monitor, float yaw) {
        monitor.setYRot(yaw);
        monitor.setYHeadRot(yaw);
        monitor.setYBodyRot(yaw);
        monitor.setXRot(0.0F);
    }

    /** Takes a screenshot and writes its middle part into the log as base64 (same helper as True Accessories). */
    private static void dump(ClientGameTestContext context, String name) {
        context.takeScreenshot(name);
        try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("screenshots"))) {
            Path file = files.filter(p -> p.getFileName().toString().contains(name))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
            if (file == null) {
                LOGGER.warn("[shot] {} not found", name);
                return;
            }
            BufferedImage image = ImageIO.read(file.toFile());
            int w = Math.min(image.getWidth(), 700);
            int h = Math.min(image.getHeight(), 420);
            BufferedImage crop = image.getSubimage((image.getWidth() - w) / 2, (image.getHeight() - h) / 2, w, h);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(crop, "png", out);
            String data = Base64.getEncoder().encodeToString(out.toByteArray());
            int parts = (data.length() + 3999) / 4000;
            for (int i = 0; i < parts; i++) {
                LOGGER.info("[shot {} {}/{}] {}", name, i + 1, parts, data.substring(i * 4000, Math.min(data.length(), (i + 1) * 4000)));
            }
        } catch (Exception e) {
            LOGGER.warn("[shot] {} failed: {}", name, e.toString());
        }
    }
}

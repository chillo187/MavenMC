package net.mavenmc.portals.gametest;

import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.portals.link.ReturnLink;
import net.mavenmc.portals.link.ReturnLinks;
import net.mavenmc.portals.link.SmartReturn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Server game tests for True Portals (default settings: Smart Return on, piglin spawning on). The portals are real
 * blocks; the decision is made through the same method the nether portal calls ({@link SmartReturn#chooseExit}).
 */
public final class TruePortalsGameTest {
    /** Builds a nether portal with 2 x 3 inner blocks along x; returns the absolute position of its lower-left inner block. */
    private static BlockPos buildPortal(GameTestHelper helper, int x, int z) {
        for (int dx = 0; dx <= 3; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                boolean frame = dx == 0 || dx == 3 || dy == 0 || dy == 4;
                if (frame) {
                    helper.setBlock(x + dx, 1 + dy, z, Blocks.OBSIDIAN);
                }
            }
        }
        for (int dx = 1; dx <= 2; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                helper.setBlock(x + dx, 1 + dy, z, Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X));
            }
        }
        return helper.absolutePos(new BlockPos(x + 1, 2, z));
    }

    private static ServerPlayer playerIn(GameTestHelper helper, BlockPos absolute) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        return player;
    }

    /** Link "arrived in portal {@code arrival} (2 x 3) of this level, came from {@code origin}". */
    private static ReturnLink link(ServerLevel level, BlockPos arrival, BlockPos origin) {
        String dim = level.dimension().identifier().toString();
        return new ReturnLink(dim, arrival.getX(), arrival.getY(), arrival.getZ(), arrival.getX() + 1, arrival.getY() + 2, arrival.getZ(),
                dim, origin.asLong());
    }

    @GameTest
    public void walkingBackLeadsToTheOriginPortalNotTheClosestOne(GameTestHelper helper) {
        BlockPos origin = buildPortal(helper, 0, 1);
        BlockPos closer = buildPortal(helper, 4, 1);
        BlockPos arrival = buildPortal(helper, 0, 4);
        ServerPlayer player = playerIn(helper, arrival.above());
        player.setAttached(SmartReturn.LINKS, ReturnLinks.EMPTY.with(link(helper.getLevel(), arrival, origin)));

        Optional<BlockPos> exit = SmartReturn.chooseExit(helper.getLevel(), player, Optional.of(closer));
        helper.assertValueEqual(Optional.of(origin), exit, "exit portal");
        helper.succeed();
    }

    @GameTest
    public void aDestroyedOriginFallsBackToVanillaAndIsForgotten(GameTestHelper helper) {
        BlockPos origin = buildPortal(helper, 0, 1);
        BlockPos closer = buildPortal(helper, 4, 1);
        BlockPos arrival = buildPortal(helper, 0, 4);
        ServerPlayer player = playerIn(helper, arrival);
        player.setAttached(SmartReturn.LINKS, ReturnLinks.EMPTY.with(link(helper.getLevel(), arrival, origin)));
        helper.getLevel().setBlock(origin, Blocks.AIR.defaultBlockState(), 3);

        Optional<BlockPos> exit = SmartReturn.chooseExit(helper.getLevel(), player, Optional.of(closer));
        helper.assertValueEqual(Optional.of(closer), exit, "exit portal");
        helper.assertTrue(player.getAttachedOrElse(SmartReturn.LINKS, ReturnLinks.EMPTY).links().isEmpty(), "broken link removed");
        helper.succeed();
    }

    @GameTest
    public void anotherPortalHasNoWayBack(GameTestHelper helper) {
        BlockPos origin = buildPortal(helper, 0, 1);
        BlockPos closer = buildPortal(helper, 4, 1);
        BlockPos arrival = buildPortal(helper, 0, 4);
        BlockPos other = buildPortal(helper, 4, 4);
        ServerPlayer player = playerIn(helper, other);
        player.setAttached(SmartReturn.LINKS, ReturnLinks.EMPTY.with(link(helper.getLevel(), arrival, origin)));

        Optional<BlockPos> exit = SmartReturn.chooseExit(helper.getLevel(), player, Optional.of(closer));
        helper.assertValueEqual(Optional.of(closer), exit, "exit portal");
        helper.succeed();
    }

    @GameTest
    public void arrivingRemembersTheWholeArrivalPortal(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos arrival = buildPortal(helper, 0, 4);
        ServerPlayer player = playerIn(helper, arrival);

        SmartReturn.remember(player, helper.getLevel(), arrival.offset(1, 2, 0), Level.NETHER, origin);
        ReturnLinks links = player.getAttachedOrElse(SmartReturn.LINKS, ReturnLinks.EMPTY);
        helper.assertValueEqual(1, links.links().size(), "links");
        ReturnLink link = links.links().getFirst();
        helper.assertValueEqual(arrival.getX(), link.minX(), "minX");
        helper.assertValueEqual(arrival.getY(), link.minY(), "minY");
        helper.assertValueEqual(arrival.getX() + 1, link.maxX(), "maxX");
        helper.assertValueEqual(arrival.getY() + 2, link.maxY(), "maxY");
        helper.assertValueEqual("minecraft:the_nether", link.originDimension(), "origin dimension");
        helper.assertValueEqual(origin.asLong(), link.originPos(), "origin portal");
        helper.succeed();
    }

    /**
     * Passengers (reference: Passengers Portal Fix, MC-67): a boat with a zombie goes through a nether portal and both
     * arrive in the nether together. Fixed in vanilla since 1.21; this test makes sure it stays that way with True Portals.
     */
    @GameTest(maxTicks = 400)
    public void aBoatWithAPassengerTravelsTogether(GameTestHelper helper) {
        BlockPos portal = buildPortal(helper, 1, 2);
        EntityType<?> boatType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("oak_boat"));
        EntityType<?> zombieType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("zombie"));
        // Centre of the 2 x 3 portal (relative x 2..3), resting on the frame's bottom row, clear of the frame sides.
        Vec3 inside = new Vec3(helper.relativePos(portal).getX() + 1.0, 2.0, helper.relativePos(portal).getZ() + 0.5);
        Entity boat = helper.spawn(boatType, inside);
        Entity zombie = helper.spawn(zombieType, inside);
        if (zombie instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        helper.assertTrue(zombie.startRiding(boat, true, true), "zombie sits in the boat");
        UUID boatId = boat.getUUID();
        UUID zombieId = zombie.getUUID();
        helper.succeedWhen(() -> {
            ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
            helper.assertTrue(nether != null, "nether exists");
            Entity arrivedBoat = nether.getEntity(boatId);
            helper.assertTrue(arrivedBoat != null, "boat arrived in the nether");
            Entity arrivedZombie = nether.getEntity(zombieId);
            helper.assertTrue(arrivedZombie != null, "zombie arrived in the nether");
            helper.assertTrue(arrivedZombie.getVehicle() == arrivedBoat, "zombie still sits in the boat");
        });
    }
}

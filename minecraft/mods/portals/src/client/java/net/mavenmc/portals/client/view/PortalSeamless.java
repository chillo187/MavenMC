package net.mavenmc.portals.client.view;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.link.ExitTurn;
import net.mavenmc.portals.view.SeamlessStatePayload;
import net.mavenmc.portals.view.SeamlessStep;
import net.mavenmc.portals.view.SeamlessTravelPayload;
import net.mavenmc.portals.view.ViewLinksPayload;
import net.mavenmc.portals.view.ViewPlace;
import net.mavenmc.portals.view.ViewPortals;
import net.mavenmc.portals.view.ViewRange;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Seamless passage, client part (see {@link net.mavenmc.portals.view.Seamless}): before every picture it checks whether
 * the eye has reached a portal that shows the other end, and if so moves the player there at once – position, the
 * position of the last tick (so the movement between ticks stays smooth), view direction and speed – and tells the
 * server. The picture in the portal was drawn from exactly that place, so nothing changes on screen.
 */
public final class PortalSeamless {
    private static Vec3 lastEye;
    private static Level lastLevel;
    private static boolean sent;
    private static boolean sentOn;
    private static int sentDistance;

    private PortalSeamless() {
    }

    /** New connection: nothing reported yet. */
    public static void reset() {
        lastEye = null;
        lastLevel = null;
        sent = false;
        sentOn = false;
    }

    /** Every client tick: tells the server when "see through portals" or the render distance changed. */
    public static void tick(Minecraft client) {
        if (client.player == null || client.getConnection() == null) {
            return;
        }
        boolean on = PortalView.enabled();
        int distance = client.options.getEffectiveRenderDistance();
        if ((!sent || on != sentOn || distance != sentDistance) && ClientPlayNetworking.canSend(SeamlessStatePayload.TYPE)) {
            ClientPlayNetworking.send(new SeamlessStatePayload(on, distance));
            sent = true;
            sentOn = on;
            sentDistance = distance;
        }
    }

    /** Seamless passage is in use: the server knows about it and the picture behind portals is drawn. */
    private static boolean active() {
        return sent && sentOn && PortalView.enabled();
    }

    /** The link whose near portal has the cell {@code pos}, if the player at {@code at} passes it seamlessly. */
    private static ViewLinksPayload.Link passable(Minecraft client, Vec3 at, BlockPos pos) {
        if (client.level == null) {
            return null;
        }
        for (ViewLinksPayload.Link link : PortalView.links()) {
            if (!ViewPortals.inside(link.from(), pos)) {
                continue;
            }
            Vec3 other = ViewPortals.aabb(link.to()).getCenter();
            if (ViewRange.reachable(at.x, at.z, other.x, other.z, client.options.getEffectiveRenderDistance())
                    && ViewPortals.upright(ViewPortals.state(client.level, link.from()))
                    && ViewPortals.upright(ViewPortals.state(client.level, link.to()))) {
                return link;
            }
            return null;
        }
        return null;
    }

    /** For the portal block: no waiting time and no warp for the local player in a portal he passes seamlessly. */
    public static boolean applies(Entity entity, BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        return entity == client.player && active() && !entity.isPassenger() && passable(client, entity.position(), pos) != null;
    }

    /** Before the camera takes the player's view for a picture. */
    public static void beforeFrame(Camera camera, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || client.level == null || !active() || client.getCameraEntity() != player || player.isPassenger()
                || !player.isAlive()) {
            lastEye = null;
            return;
        }
        Vec3 eye = player.getEyePosition(camera.getCameraEntityPartialTicks(delta));
        Vec3 prev = lastEye;
        lastEye = eye;
        if (prev == null || lastLevel != client.level || prev.distanceToSqr(eye) > 9.0) {
            // First picture, new world or a jump (teleport, respawn): no movement to follow.
            lastLevel = client.level;
            return;
        }
        for (ViewLinksPayload.Link link : PortalView.links()) {
            AABB box = ViewPortals.aabb(link.from());
            if (!box.inflate(3.0).contains(eye)) {
                continue;
            }
            BlockState fromState = ViewPortals.state(client.level, link.from());
            if (!ViewPortals.upright(fromState)) {
                continue;
            }
            Vec3 center = box.getCenter();
            Vec3 normal = ViewPortals.normal(fromState, link.from());
            Vec3 through = SeamlessStep.reached(prev, eye, center, normal);
            if (through == null) {
                continue;
            }
            BlockPos cell = BlockPos.containing(through);
            if (!(client.level.getBlockState(cell).getBlock() instanceof NetherPortalBlock) || !link.equals(passable(client, eye, cell))) {
                continue;
            }
            BlockState toState = ViewPortals.state(client.level, link.to());
            boolean turned = ExitTurn.turns(fromState, toState);
            boolean positiveSide = SeamlessStep.positiveSide(prev, center, normal);
            Vec3 away = positiveSide ? normal.scale(-1) : normal;
            Vec3 cutNormal = turned ? ExitTurn.quarter(away) : away;
            Vec3 passage = ViewPlace.passage(ViewPortals.aabb(link.to()).getCenter(), cutNormal);
            move(player, center, passage, turned);
            ClientPlayNetworking.send(new SeamlessTravelPayload(cell, positiveSide));
            lastEye = ViewPlace.carry(eye, center, passage, turned);
            PortalView.arrived();
            return;
        }
    }

    private static void move(LocalPlayer player, Vec3 fromCenter, Vec3 passage, boolean turned) {
        Vec3 now = ViewPlace.carry(player.position(), fromCenter, passage, turned);
        Vec3 old = ViewPlace.carry(new Vec3(player.xo, player.yo, player.zo), fromCenter, passage, turned);
        Vec3 oldDrawn = ViewPlace.carry(new Vec3(player.xOld, player.yOld, player.zOld), fromCenter, passage, turned);
        player.setPos(now.x, now.y, now.z);
        player.xo = old.x;
        player.yo = old.y;
        player.zo = old.z;
        player.xOld = oldDrawn.x;
        player.yOld = oldDrawn.y;
        player.zOld = oldDrawn.z;
        if (turned) {
            float turn = 90.0F;
            player.setYRot(player.getYRot() + turn);
            player.yRotO += turn;
            player.yHeadRot += turn;
            player.yHeadRotO += turn;
            player.yBodyRot += turn;
            player.yBodyRotO += turn;
            player.yBob += turn;
            player.yBobO += turn;
            player.setDeltaMovement(ExitTurn.quarter(player.getDeltaMovement()));
        }
    }
}

package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.design.BlueprintGhostsPayload;
import net.mavenmc.portals.design.PlaceGhostBlockPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The frame blocks still missing in the blueprints of the player's dimension (sent by the server), drawn as ghosts in
 * full block size. With a block in hand the blueprint block under the crosshair lights up when the block is the right
 * one and turns red when it is another; a right-click sets the block exactly into the aimed blueprint cell – also in the air –
 * as the blueprint wants it (owner feedback 2026-12-12). The server checks everything again.
 */
final class BlueprintGhosts {
    /** Blueprint blue: ghosts are tinted light blue, the classic blueprint look. */
    private static final int TINT = 0x9CC8FF;
    private static final int LIT = 0xFFFFFF;
    private static final int WRONG = 0xFF4040;

    private record Cell(BlockPos pos, Block block, long control) {
    }

    private record Hover(Cell cell, InteractionHand hand, boolean right) {
    }

    private static List<Cell> cells = List.of();
    private static Hover hover;

    private BlueprintGhosts() {
    }

    static void accept(BlueprintGhostsPayload payload) {
        List<Cell> list = new ArrayList<>(payload.ghosts().size());
        for (BlueprintGhostsPayload.Ghost ghost : payload.ghosts()) {
            Identifier id = Identifier.tryParse(ghost.block());
            Block block = id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
            list.add(new Cell(ghost.pos(), block, ghost.control()));
        }
        cells = List.copyOf(list);
        hover = null;
    }

    static void clear() {
        cells = List.of();
        hover = null;
    }

    /** The ghosts to draw; the aimed-at blueprint block lit (right block in hand) or red (another block). */
    static List<GhostRenderer.Ghost> ghosts() {
        List<GhostRenderer.Ghost> list = new ArrayList<>(cells.size());
        Hover h = hover;
        for (Cell cell : cells) {
            int rgb = TINT;
            float alpha = 0.55F;
            // Only the aimed-at block changes (owner feedback 2026-12-12).
            if (h != null && h.cell().pos().equals(cell.pos())) {
                rgb = h.right() ? LIT : WRONG;
                alpha = h.right() ? 0.8F : 0.6F;
            }
            list.add(new GhostRenderer.Ghost(cell.pos(), cell.block().defaultBlockState(), rgb, alpha));
        }
        return list;
    }

    /**
     * Called at the start of every client tick, before the game handles its keys: finds the aimed-at blueprint block and
     * takes the right-click for it, so the game does not place the block where it would without the blueprint.
     */
    static void tick(Minecraft minecraft) {
        hover = find(minecraft);
        if (hover == null || minecraft.gui.screen() != null) {
            return;
        }
        KeyMapping use = minecraft.options.keyUse;
        boolean clicked = false;
        while (use.consumeClick()) {
            clicked = true;
        }
        if (use.isDown()) {
            // Holding the key would let the game place the block at its own spot: one block per click instead.
            use.setDown(false);
        }
        if (clicked) {
            ClientPlayNetworking.send(new PlaceGhostBlockPayload(hover.cell().pos(), hover.hand() == InteractionHand.OFF_HAND ? 1 : 0));
        }
    }

    private static Hover find(Minecraft minecraft) {
        if (cells.isEmpty() || minecraft.player == null || minecraft.level == null || minecraft.player.isSpectator()) {
            return null;
        }
        InteractionHand hand = InteractionHand.MAIN_HAND;
        ItemStack stack = minecraft.player.getMainHandItem();
        if (!(stack.getItem() instanceof BlockItem)) {
            hand = InteractionHand.OFF_HAND;
            stack = minecraft.player.getOffhandItem();
            if (!(stack.getItem() instanceof BlockItem)) {
                return null;
            }
        }
        Vec3 eye = minecraft.player.getEyePosition();
        double range = minecraft.player.blockInteractionRange();
        Vec3 end = eye.add(minecraft.player.getLookAngle().scale(range));
        // Only blueprint blocks in front of the block the player looks at count.
        double limit = range * range;
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            limit = hit.getLocation().distanceToSqr(eye);
        }
        Cell best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Cell cell : cells) {
            if (Vec3.atCenterOf(cell.pos()).distanceToSqr(eye) > (range + 1) * (range + 1)) {
                continue;
            }
            Optional<Vec3> point = new AABB(cell.pos()).clip(eye, end);
            if (point.isEmpty()) {
                continue;
            }
            double distance = point.get().distanceToSqr(eye);
            BlockState there = minecraft.level.getBlockState(cell.pos());
            if (distance < bestDistance && distance <= limit + 1.0E-4 && (there.isAir() || there.canBeReplaced())) {
                best = cell;
                bestDistance = distance;
            }
        }
        return best == null ? null : new Hover(best, hand, ((BlockItem) stack.getItem()).getBlock() == best.block());
    }
}

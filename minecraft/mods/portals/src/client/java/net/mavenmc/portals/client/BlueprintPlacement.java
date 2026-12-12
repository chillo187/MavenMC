package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.design.BuildPortalPayload;
import net.mavenmc.portals.design.PortalBuilder;
import net.mavenmc.portals.design.PortalForm;
import net.mavenmc.portals.design.PortalOrientation;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.style.PortalStyles;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Blueprint control (TP8g, owner feedback 2026-12-12): after "Place blueprint" the designed portal floats in front of the
 * player as a see-through preview. Right-click places it, left-click turns it (standing: north–south / east–west;
 * lying: the direction it reaches), looking up or down moves it higher or lower (never into the ground), pressing the
 * mouse wheel cancels. A small control window shows the keys. While the blueprint control is active the game's other
 * key bindings for using, attacking, picking, dropping, swapping and the inventory do nothing; movement, Esc, F1, F3 and
 * F5 keep working.
 */
final class BlueprintPlacement {
    private static final int PANEL = 0xC0101018;
    private static BuildPortalPayload design;
    private static boolean lying;
    /** Standing: NORTH_SOUTH or EAST_WEST; lying: the direction the portal reaches. */
    private static PortalOrientation standing = PortalOrientation.NORTH_SOUTH;
    private static Direction reach = Direction.NORTH;

    private BlueprintPlacement() {
    }

    /** Starts the blueprint control; {@code lyingPortal} from the designer, the direction from the player's view. */
    static void start(BuildPortalPayload payload, boolean lyingPortal) {
        design = payload;
        lying = lyingPortal;
        Minecraft minecraft = Minecraft.getInstance();
        Direction view = minecraft.player == null ? Direction.NORTH : minecraft.player.getDirection();
        standing = PortalOrientation.facing(view);
        reach = view;
    }

    static boolean active() {
        return design != null;
    }

    static void cancel() {
        design = null;
    }

    private static PortalOrientation orientation() {
        return lying ? PortalOrientation.LYING : standing;
    }

    /** The middle of the bottom frame: in front of the player, height from the view, never inside the ground. */
    private static BlockPos anchor(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || design == null) {
            return null;
        }
        Vec3 eye = minecraft.player.getEyePosition();
        float yaw = minecraft.player.getYRot() * Mth.DEG_TO_RAD;
        float pitch = Mth.clamp(minecraft.player.getXRot(), -60.0F, 60.0F) * Mth.DEG_TO_RAD;
        double distance = Math.max(4.0, Math.max(design.width(), lying ? 2 : 0) / 2.0 + 3.0);
        double x = eye.x - Math.sin(yaw) * distance;
        double z = eye.z + Math.cos(yaw) * distance;
        double y = eye.y - Math.tan(pitch) * distance - 1.5;
        BlockPos pos = BlockPos.containing(x, y, z);
        // Not into the ground: move up until the bottom frame cell is free.
        for (int i = 0; i < 64 && !free(minecraft, pos); i++) {
            pos = pos.above();
        }
        return pos;
    }

    private static boolean free(Minecraft minecraft, BlockPos pos) {
        BlockState state = minecraft.level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }

    private static Direction facing() {
        return lying ? reach : standing == PortalOrientation.NORTH_SOUTH ? Direction.NORTH : Direction.EAST;
    }

    /** Called at the start of every client tick, before the game handles its keys. */
    static void tick(Minecraft minecraft) {
        if (design == null) {
            return;
        }
        if (minecraft.player == null) {
            cancel();
            return;
        }
        if (minecraft.gui.screen() != null) {
            return;
        }
        boolean place = consume(minecraft.options.keyUse);
        boolean turn = consume(minecraft.options.keyAttack);
        boolean stop = consume(minecraft.options.keyPickItem);
        // Other key bindings do nothing while the blueprint control is active.
        consume(minecraft.options.keyDrop);
        consume(minecraft.options.keySwapOffhand);
        consume(minecraft.options.keyInventory);
        for (KeyMapping slot : minecraft.options.keyHotbarSlots) {
            consume(slot);
        }
        if (stop) {
            cancel();
            return;
        }
        if (turn) {
            if (lying) {
                reach = reach.getClockWise();
            } else {
                standing = standing == PortalOrientation.NORTH_SOUTH ? PortalOrientation.EAST_WEST : PortalOrientation.NORTH_SOUTH;
            }
        }
        if (place) {
            BlockPos anchor = anchor(minecraft);
            if (anchor != null) {
                BuildPortalPayload d = design;
                ClientPlayNetworking.send(new BuildPortalPayload(d.control(), BuildPortalPayload.BLUEPRINT, d.form(), d.width(), d.height(),
                        orientation().ordinal(), d.color(), d.frame(), d.name(), d.frequency(), d.ignition(), d.item(), anchor,
                        facing().get2DDataValue(), d.style()));
                cancel();
            }
        }
    }

    /** Takes every press of the key and releases it, so the game does not act on it. */
    private static boolean consume(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) {
            pressed = true;
        }
        key.setDown(false);
        return pressed;
    }

    /** The preview ghosts: frame blocks and portal surface of the design in front of the player. */
    static List<GhostRenderer.Ghost> preview(Minecraft minecraft) {
        BuildPortalPayload d = design;
        BlockPos anchor = d == null ? null : anchor(minecraft);
        if (anchor == null) {
            return List.of();
        }
        PortalOrientation orientation = orientation();
        PortalBuilder.Plan plan = PortalBuilder.plan(anchor, facing(), PortalForm.values()[Math.floorMod(d.form(), PortalForm.values().length)],
                d.width(), d.height(), orientation);
        Identifier id = Identifier.tryParse(d.frame());
        Block frame = id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
        BlockState surface = orientation == PortalOrientation.LYING
                ? LyingPortals.block().defaultBlockState()
                : Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS,
                        orientation == PortalOrientation.NORTH_SOUTH ? Direction.Axis.X : Direction.Axis.Z);
        surface = PortalStyles.withSurface(surface.setValue(PortalColors.COLOR, PortalColor.values()[Math.floorMod(d.color(), PortalColor.values().length)]),
                PortalStyles.surfaceOf(d.style()));
        List<GhostRenderer.Ghost> ghosts = new ArrayList<>();
        for (BlockPos pos : plan.frame()) {
            ghosts.add(new GhostRenderer.Ghost(pos, frame.defaultBlockState(), 0xFFFFFF, 0.6F));
        }
        for (BlockPos pos : plan.portal()) {
            ghosts.add(new GhostRenderer.Ghost(pos, surface, 0xFFFFFF, 0.45F));
        }
        return ghosts;
    }

    /** The small control window while the blueprint control is active. */
    static void hud(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (design == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Component direction = Component.translatable(lying
                ? "true_portals.designer.reach." + reach.getSerializedName()
                : "true_portals.designer.orientation." + standing.name().toLowerCase(java.util.Locale.ROOT));
        List<Component> lines = List.of(
                Component.translatable("true_portals.blueprint_control.title"),
                Component.translatable("true_portals.blueprint_control.place"),
                Component.translatable("true_portals.blueprint_control.turn", direction),
                Component.translatable("true_portals.blueprint_control.height"),
                Component.translatable("true_portals.blueprint_control.cancel"));
        int width = 0;
        for (Component line : lines) {
            width = Math.max(width, minecraft.font.width(line));
        }
        int x = 8;
        int y = 8;
        graphics.fill(x - 4, y - 4, x + width + 4, y + lines.size() * 11 + 2, PANEL);
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(minecraft.font, lines.get(i), x, y + i * 11, i == 0 ? 0xFFB98CFF : 0xFFFFFFFF, true);
        }
    }
}

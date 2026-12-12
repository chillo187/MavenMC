package net.mavenmc.portals.design;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.frame.FrameBlocks;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.label.PortalLabels;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.mixin.BlockDisplayAccessor;
import net.mavenmc.portals.mixin.DisplayAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Blueprints (TP8g, owner concept 2026-12-12): a designed portal placed as a hologram at its Portal Control Block. Every
 * missing frame block floats as a small glowing copy at its place, the portal surface as a see-through pane; the
 * holograms are vanilla block display entities (owner decision A: safe, looks the same everywhere; a full-size ghost
 * preview can come later). Players build the frame with real blocks (wrong blocks do not count); the blueprint's
 * ignition (TP8h: fire, item, water, lava or automatic) opens the designed portal (colour, name, frequency), the control
 * block becomes the bottom frame.
 * Creative players can "finish now". Every {@link #INTERVAL} ticks the holograms of loaded blueprints are synced.
 */
public final class Blueprints {
    /** Result of placing or finishing. */
    public enum Result { PLACED, FINISHED, CANCELLED, BLOCKED, INVALID, NOT_COMPLETE }

    public static final String ENTITY_TAG = "true_portals.blueprint";
    static final int INTERVAL = 20;
    private static final Transformation SMALL = new Transformation(new Vector3f(0.25F, 0.25F, 0.25F), new Quaternionf(),
            new Vector3f(0.5F, 0.5F, 0.5F), new Quaternionf());
    private static final Transformation FULL = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.0F, 1.0F, 1.0F),
            new Quaternionf());

    private Blueprints() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(Blueprints::useItem);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % INTERVAL == 0) {
                sync(server);
            }
        });
    }

    /** The blueprint placed at this control block. */
    public static Optional<Blueprint> at(ServerLevel level, BlockPos control) {
        String dim = key(level.dimension());
        long pos = control.asLong();
        return BlueprintData.get(level.getServer()).blueprints().stream()
                .filter(b -> b.dimension().equals(dim) && b.control() == pos).findFirst();
    }

    /** Places a blueprint: same checks as building, but cells may already hold the right frame block. */
    public static Result place(ServerLevel level, BlockPos control, Direction facing, PortalForm form, int width, int height,
                               PortalOrientation orientation, PortalColor color, Block frame, String name, int frequency,
                               Ignition ignition, String item) {
        if (!PortalForm.validSize(width, height) || !FrameBlocks.allowed(frame) || at(level, control).isPresent()) {
            return Result.INVALID;
        }
        PortalBuilder.Plan plan = PortalBuilder.plan(control, facing, form, width, height, orientation);
        for (BlockPos pos : plan.portal()) {
            if (!PortalBuilder.free(level, pos, control)) {
                return Result.BLOCKED;
            }
        }
        for (BlockPos pos : plan.frame()) {
            if (!PortalBuilder.free(level, pos, control) && !level.getBlockState(pos).is(frame)) {
                return Result.BLOCKED;
            }
        }
        BlueprintData data = BlueprintData.get(level.getServer());
        data.blueprints().add(new Blueprint(key(level.dimension()), control.asLong(), facing.get2DDataValue(), form.ordinal(), width,
                height, orientation.ordinal(), color.ordinal(), BuiltInRegistries.BLOCK.getKey(frame).toString(), name.strip(), frequency,
                ignition.ordinal(), item));
        data.setDirty();
        sync(level.getServer());
        return Result.PLACED;
    }

    /** Frame blocks still missing and all frame blocks (the control block counts as done). */
    public static int[] progress(ServerLevel level, Blueprint blueprint) {
        Block frame = frame(blueprint);
        BlockPos control = blueprint.controlPos();
        int total = 0;
        int done = 0;
        for (BlockPos pos : blueprint.plan().frame()) {
            if (pos.equals(control)) {
                continue;
            }
            total++;
            if (level.getBlockState(pos).is(frame)) {
                done++;
            }
        }
        return new int[] {done, total};
    }

    /**
     * Right-click on a block of a finished blueprint (TP8h): the chosen item opens an "item" blueprint (one is used up in
     * survival), a water or lava bucket a "water"/"lava" blueprint (the bucket is emptied in survival; no fluid is placed).
     * The clicked block or the block in front of the clicked face must belong to the blueprint.
     */
    public static InteractionResult useItem(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || player.isSpectator() || !(level instanceof ServerLevel server)) {
            return InteractionResult.PASS;
        }
        String dim = key(server.dimension());
        BlockPos clicked = hit.getBlockPos();
        BlockPos front = clicked.relative(hit.getDirection());
        for (Blueprint blueprint : new ArrayList<>(BlueprintData.get(server.getServer()).blueprints())) {
            if (!blueprint.dimension().equals(dim) || !server.isLoaded(blueprint.controlPos()) || !matches(blueprint, stack)) {
                continue;
            }
            PortalBuilder.Plan plan = blueprint.plan();
            boolean part = plan.frame().contains(clicked) || plan.portal().contains(clicked) || plan.portal().contains(front);
            if (!part || !complete(server, blueprint)) {
                continue;
            }
            finish(server, blueprint);
            if (!player.getAbilities().instabuild) {
                if (blueprint.ignitionMethod() == Ignition.ITEM) {
                    stack.consume(1, player);
                } else {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
            }
            level.playSound(null, front, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.5F, 1.2F);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static boolean matches(Blueprint blueprint, ItemStack stack) {
        return switch (blueprint.ignitionMethod()) {
            case ITEM -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(blueprint.item());
            case WATER -> stack.is(Items.WATER_BUCKET);
            case LAVA -> stack.is(Items.LAVA_BUCKET);
            default -> false;
        };
    }

    /** Fire appeared at {@code firePos}: opens a blueprint whose frame is complete and that has this cell. */
    public static boolean tryIgnite(Level level, BlockPos firePos) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        String dim = key(server.dimension());
        for (Blueprint blueprint : new ArrayList<>(BlueprintData.get(server.getServer()).blueprints())) {
            if (blueprint.ignitionMethod() == Ignition.FIRE && blueprint.dimension().equals(dim) && server.isLoaded(blueprint.controlPos())
                    && blueprint.plan().portal().contains(firePos) && complete(server, blueprint)) {
                finish(server, blueprint);
                return true;
            }
        }
        return false;
    }

    /** "Finish now" (creative): sets the missing frame blocks and opens the portal; the surface must be free. */
    public static Result finishNow(ServerLevel level, BlockPos control) {
        Optional<Blueprint> blueprint = at(level, control);
        if (blueprint.isEmpty()) {
            return Result.INVALID;
        }
        for (BlockPos pos : blueprint.get().plan().portal()) {
            if (!surfaceFree(level, pos)) {
                return Result.BLOCKED;
            }
        }
        finish(level, blueprint.get());
        return Result.FINISHED;
    }

    public static Result cancel(ServerLevel level, BlockPos control) {
        Optional<Blueprint> blueprint = at(level, control);
        if (blueprint.isEmpty()) {
            return Result.INVALID;
        }
        remove(level, blueprint.get());
        return Result.CANCELLED;
    }

    private static boolean complete(ServerLevel level, Blueprint blueprint) {
        int[] progress = progress(level, blueprint);
        if (progress[0] < progress[1]) {
            return false;
        }
        for (BlockPos pos : blueprint.plan().portal()) {
            if (!surfaceFree(level, pos)) {
                return false;
            }
        }
        return true;
    }

    private static boolean surfaceFree(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
    }

    private static void finish(ServerLevel level, Blueprint blueprint) {
        remove(level, blueprint);
        PortalBuilder.Plan plan = blueprint.plan();
        PortalBuilder.place(level, plan, blueprint.controlPos(), blueprint.portalOrientation(),
                PortalColor.values()[Math.floorMod(blueprint.color(), PortalColor.values().length)], frame(blueprint));
        BlockPos inside = plan.portal().get(0);
        if (!blueprint.name().isBlank()) {
            PortalLabels.set(level, inside, blueprint.name(), PortalLabel.WHITE, PortalLabel.DEFAULT_RANGE, false);
        }
        if (blueprint.frequency() >= 0) {
            Frequencies.set(level, inside, blueprint.frequency());
        }
    }

    private static void remove(ServerLevel level, Blueprint blueprint) {
        BlueprintData data = BlueprintData.get(level.getServer());
        data.blueprints().remove(blueprint);
        data.setDirty();
        if (level.isLoaded(blueprint.controlPos())) {
            PortalBuilder.Plan plan = blueprint.plan();
            plan.frame().forEach(pos -> holograms(level, pos).forEach(Display.BlockDisplay::discard));
            plan.portal().forEach(pos -> holograms(level, pos).forEach(Display.BlockDisplay::discard));
        }
    }

    /** Brings the holograms of every loaded blueprint up to date; a broken control block ends its blueprint. */
    public static void sync(MinecraftServer server) {
        BlueprintData data = BlueprintData.get(server);
        if (data.blueprints().isEmpty()) {
            return;
        }
        for (Blueprint blueprint : new ArrayList<>(data.blueprints())) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(blueprint.dimension())));
            if (level == null || !level.isLoaded(blueprint.controlPos())) {
                continue;
            }
            if (!level.getBlockState(blueprint.controlPos()).is(PortalDesigner.block())) {
                remove(level, blueprint);
                continue;
            }
            if (blueprint.ignitionMethod() == Ignition.AUTOMATIC && complete(level, blueprint)) {
                // "Automatic": opens as soon as the last frame block is set.
                finish(level, blueprint);
                continue;
            }
            Block frame = frame(blueprint);
            PortalBuilder.Plan plan = blueprint.plan();
            for (BlockPos pos : plan.frame()) {
                boolean missing = !pos.equals(blueprint.controlPos()) && !level.getBlockState(pos).is(frame);
                show(level, pos, missing ? frame.defaultBlockState() : null, true);
            }
            BlockState surface = surface(blueprint);
            for (BlockPos pos : plan.portal()) {
                BlockState state = level.getBlockState(pos);
                show(level, pos, state.isAir() || state.canBeReplaced() ? surface : null, false);
            }
        }
    }

    /** Shows {@code state} as hologram at {@code pos} (small and glowing for frame blocks), or removes it ({@code null}). */
    private static void show(ServerLevel level, BlockPos pos, BlockState state, boolean frameBlock) {
        List<Display.BlockDisplay> found = holograms(level, pos);
        if (state == null) {
            found.forEach(Display.BlockDisplay::discard);
            return;
        }
        if (!found.isEmpty()) {
            for (int i = 1; i < found.size(); i++) {
                found.get(i).discard();
            }
            return;
        }
        Display.BlockDisplay display = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
        display.setPos(pos.getX(), pos.getY(), pos.getZ());
        display.addTag(ENTITY_TAG);
        ((BlockDisplayAccessor) display).truePortals$setBlockState(state);
        ((DisplayAccessor) display).truePortals$setTransformation(frameBlock ? SMALL : FULL);
        ((DisplayAccessor) display).truePortals$setViewRange(0.75F);
        if (frameBlock) {
            display.setGlowingTag(true);
        }
        level.addFreshEntity(display);
    }

    private static List<Display.BlockDisplay> holograms(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(Display.BlockDisplay.class,
                new AABB(pos.getX() - 0.1, pos.getY() - 0.1, pos.getZ() - 0.1, pos.getX() + 0.1, pos.getY() + 0.1, pos.getZ() + 0.1),
                d -> d.entityTags().contains(ENTITY_TAG) && d.blockPosition().equals(pos));
    }

    private static BlockState surface(Blueprint blueprint) {
        PortalColor color = PortalColor.values()[Math.floorMod(blueprint.color(), PortalColor.values().length)];
        BlockState surface = blueprint.portalOrientation() == PortalOrientation.LYING
                ? LyingPortals.block().defaultBlockState()
                : Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS,
                        blueprint.portalOrientation() == PortalOrientation.NORTH_SOUTH ? Direction.Axis.X : Direction.Axis.Z);
        return surface.setValue(PortalColors.COLOR, color);
    }

    private static Block frame(Blueprint blueprint) {
        Identifier id = Identifier.tryParse(blueprint.frame());
        Block block = id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
        return block == Blocks.AIR ? Blocks.OBSIDIAN : block;
    }

    private static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }
}

package net.mavenmc.portals.design;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.frame.FrameBlocks;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.label.PortalLabels;
import net.mavenmc.portals.style.PortalStyles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Blueprints (TP8g, reworked after owner feedback 2026-12-12): the designed portal is first moved around as a preview with
 * the cursor (client side) and placed where the player confirms. From then on the client shows only the frame blocks
 * that still have to be set, as see-through blueprint blocks (drawn by the client; no entities). Players build the frame
 * with real blocks (wrong blocks do not count); the blueprint's ignition (fire, item, liquid or automatic) opens the
 * designed portal with colour, name and frequency. The control block keeps the blueprint (progress, finish now in
 * creative, cancel); breaking it ends the blueprint. Every {@link #INTERVAL} ticks the blueprints are checked and the
 * clients get the missing blocks of their dimension when they changed.
 */
public final class Blueprints {
    /** Result of placing or finishing. */
    public enum Result { PLACED, FINISHED, CANCELLED, BLOCKED, INVALID, NOT_COMPLETE }

    /** Tag of the block display holograms of the first version; they are removed when they load. */
    public static final String ENTITY_TAG = "true_portals.blueprint";
    /** How far from its control block a blueprint may be placed. */
    public static final int MAX_DISTANCE = 64;
    static final int INTERVAL = 20;
    private static final Map<String, List<BlueprintGhostsPayload.Ghost>> SENT = new HashMap<>();

    private Blueprints() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(Blueprints::useItem);
        UseItemCallback.EVENT.register((player, level, hand) ->
                useInAir(player, level, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.entityTags().contains(ENTITY_TAG)) {
                entity.discard();
            }
        });
        ServerLifecycleEvents.SERVER_STARTING.register(server -> SENT.clear());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendGhosts(handler.getPlayer()));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> sendGhosts(player));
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

    /**
     * Places a blueprint at {@code anchor} (middle of the bottom frame, chosen in the preview): every cell must be air,
     * replaceable or – for frame cells – already the right block; the control block must stay outside.
     */
    public static Result place(ServerLevel level, BlockPos control, BlockPos anchor, Direction facing, PortalForm form, int width,
                               int height, PortalOrientation orientation, PortalColor color, Block frame, String name, int frequency,
                               Ignition ignition, String item, int style) {
        if (!PortalForm.validSize(width, height) || !FrameBlocks.allowed(frame) || at(level, control).isPresent()
                || facing.getAxis().isVertical() || anchor.distSqr(control) > (double) MAX_DISTANCE * MAX_DISTANCE) {
            return Result.INVALID;
        }
        PortalBuilder.Plan plan = PortalBuilder.plan(anchor, facing, form, width, height, orientation);
        for (BlockPos pos : plan.portal()) {
            if (pos.equals(control) || !surfaceFree(level, pos)) {
                return Result.BLOCKED;
            }
        }
        for (BlockPos pos : plan.frame()) {
            BlockState state = level.getBlockState(pos);
            if (pos.equals(control) || !level.isInWorldBounds(pos) || !(state.isAir() || state.canBeReplaced() || state.is(frame))) {
                return Result.BLOCKED;
            }
        }
        BlueprintData data = BlueprintData.get(level.getServer());
        data.blueprints().add(new Blueprint(key(level.dimension()), control.asLong(), facing.get2DDataValue(), form.ordinal(), width,
                height, orientation.ordinal(), color.ordinal(), BuiltInRegistries.BLOCK.getKey(frame).toString(), name.strip(), frequency,
                ignition.ordinal(), item, anchor.asLong(), style));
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
            if (pos.equals(control) && level.getBlockState(pos).is(PortalDesigner.block())) {
                // Blueprints of the first version were built around their control block.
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

    /**
     * Using the item in the air while looking into a finished blueprint (a bucket is used on its target, not on a block):
     * the cells along the view up to 6 blocks are checked; the fluid is never poured out.
     */
    public static boolean useInAir(Player player, Level level, InteractionHand hand) {
        if (!(level instanceof ServerLevel)) {
            return false;
        }
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        for (double d = 0.5; d <= 6.0; d += 0.25) {
            BlockPos cell = BlockPos.containing(eye.add(look.scale(d)));
            InteractionResult result = useItem(player, level, hand, new BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(cell),
                    Direction.UP, cell, false));
            if (result != InteractionResult.PASS) {
                return true;
            }
        }
        return false;
    }

    private static boolean matches(Blueprint blueprint, ItemStack stack) {
        return switch (blueprint.ignitionMethod()) {
            case ITEM -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(blueprint.item());
            case WATER -> stack.is(Items.WATER_BUCKET);
            case LAVA -> stack.is(Items.LAVA_BUCKET);
            case LIQUID -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(blueprint.item());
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
        // The control block has done its job: it disappears with the finished portal (owner feedback 2026-12-12).
        BlockPos control = blueprint.controlPos();
        if (level.isLoaded(control) && level.getBlockState(control).is(PortalDesigner.block())) {
            level.setBlock(control, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        PortalBuilder.Plan plan = blueprint.plan();
        PortalBuilder.place(level, plan, blueprint.anchorPos(), blueprint.portalOrientation(),
                PortalColor.values()[Math.floorMod(blueprint.color(), PortalColor.values().length)], frame(blueprint));
        BlockPos inside = plan.portal().get(0);
        PortalStyles.apply(level, inside, blueprint.style());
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
        sync(level.getServer());
    }

    /**
     * Checks every loaded blueprint (a broken control block ends it, "automatic" opens a finished one) and sends the
     * missing blocks of each dimension to its players when they changed.
     */
    public static void sync(MinecraftServer server) {
        BlueprintData data = BlueprintData.get(server);
        if (data.blueprints().isEmpty() && SENT.isEmpty()) {
            return;
        }
        Map<String, List<BlueprintGhostsPayload.Ghost>> ghosts = new HashMap<>();
        for (Blueprint blueprint : new ArrayList<>(data.blueprints())) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(blueprint.dimension())));
            if (level == null) {
                continue;
            }
            if (level.isLoaded(blueprint.controlPos())) {
                if (!level.getBlockState(blueprint.controlPos()).is(PortalDesigner.block())) {
                    data.blueprints().remove(blueprint);
                    data.setDirty();
                    continue;
                }
                if (blueprint.ignitionMethod() == Ignition.AUTOMATIC && complete(level, blueprint)) {
                    // "Automatic": opens as soon as the last frame block is set.
                    finish(level, blueprint);
                    continue;
                }
            }
            Block frame = frame(blueprint);
            String id = BuiltInRegistries.BLOCK.getKey(frame).toString();
            List<BlueprintGhostsPayload.Ghost> list = ghosts.computeIfAbsent(blueprint.dimension(), d -> new ArrayList<>());
            for (BlockPos pos : blueprint.plan().frame()) {
                BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
                if (state == null || !(state.is(frame) || pos.equals(blueprint.controlPos()) && state.is(PortalDesigner.block()))) {
                    list.add(new BlueprintGhostsPayload.Ghost(pos, id, blueprint.control()));
                }
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            String dim = key(level.dimension());
            List<BlueprintGhostsPayload.Ghost> now = ghosts.getOrDefault(dim, List.of());
            if (!now.equals(SENT.getOrDefault(dim, List.of()))) {
                SENT.put(dim, now);
                for (ServerPlayer player : level.players()) {
                    send(player, now);
                }
            }
        }
    }

    /** Result of right-clicking a blueprint block. */
    public enum GhostResult { PLACED, WRONG_BLOCK_PLACED, INVALID }

    /**
     * Right-click on a blueprint block with a block in hand (owner feedback 2026-12-12): the block goes exactly into
     * that cell – also in the air – the right one as the blueprint wants it (its default state, not turned by the view),
     * another block anyway (the blueprint shows it red beforehand). Checked: reach, a missing frame cell of a blueprint
     * in this dimension, a free cell and a block item; one item is used up in survival.
     */
    public static GhostResult placeGhost(ServerPlayer player, BlockPos pos, InteractionHand hand) {
        ServerLevel level = player.level();
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof BlockItem item) || player.isSpectator() || !level.isLoaded(pos)
                || player.getEyePosition().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos))
                        > (player.blockInteractionRange() + 1) * (player.blockInteractionRange() + 1)) {
            return GhostResult.INVALID;
        }
        BlockState there = level.getBlockState(pos);
        if (!(there.isAir() || there.canBeReplaced()) || !level.mayInteract(player, pos)) {
            return GhostResult.INVALID;
        }
        String dim = key(level.dimension());
        for (Blueprint blueprint : BlueprintData.get(level.getServer()).blueprints()) {
            if (!blueprint.dimension().equals(dim) || !blueprint.plan().frame().contains(pos)) {
                continue;
            }
            Block frame = frame(blueprint);
            boolean right = item.getBlock() == frame;
            BlockState state = item.getBlock().defaultBlockState();
            level.setBlock(pos, state, Block.UPDATE_ALL);
            // The arm swings like when a block is placed normally (also seen by the player himself).
            player.swing(hand, stack.getAttackAnimation(), true);
            stack.consume(1, player);
            level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            sync(level.getServer());
            return right ? GhostResult.PLACED : GhostResult.WRONG_BLOCK_PLACED;
        }
        return GhostResult.INVALID;
    }

    private static void sendGhosts(ServerPlayer player) {
        send(player, SENT.getOrDefault(key(player.level().dimension()), List.of()));
    }

    private static void send(ServerPlayer player, List<BlueprintGhostsPayload.Ghost> ghosts) {
        if (ServerPlayNetworking.canSend(player, BlueprintGhostsPayload.TYPE)) {
            ServerPlayNetworking.send(player, new BlueprintGhostsPayload(ghosts));
        }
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

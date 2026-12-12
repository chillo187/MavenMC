package net.mavenmc.portals.editor;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.style.ParticleStyle;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalStyles;
import net.mavenmc.portals.style.PortalSurface;
import net.mavenmc.portals.config.PortalsConfig;
import net.mavenmc.portals.destination.DestinationEntry;
import net.mavenmc.portals.destination.DestinationMode;
import net.mavenmc.portals.destination.Destinations;
import net.mavenmc.portals.destination.HubOpenPayload;
import net.mavenmc.portals.destination.HubSelectPayload;
import net.mavenmc.portals.destination.NamedPortalsPayload;
import net.mavenmc.portals.destination.SetDestinationPayload;
import net.mavenmc.portals.destination.Target;
import net.mavenmc.portals.frame.PortalFrames;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.frequency.FrequencyEntry;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.label.PortalLabels;
import net.mavenmc.portals.link.FixedLink;
import net.mavenmc.portals.link.FixedPortalLinks;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Portal editor, server side (TP8a): the Portal Stick item, the editor's network messages and their checks. Everyone
 * may edit every portal for now; a new colour removes the portal's fixed links after a warning in the editor (owner decision 2026-12-11; owners and permissions come with the editor's
 * "Permissions" category); changes in the editor are free.
 */
public final class PortalEditor {
    public static final ResourceKey<Item> STICK_KEY = ResourceKey.create(Registries.ITEM, TruePortals.id("portal_stick"));
    private static Item stick;

    private PortalEditor() {
    }

    public static void register() {
        stick = Registry.register(BuiltInRegistries.ITEM, STICK_KEY,
                new PortalStickItem(new Item.Properties().stacksTo(1).setId(STICK_KEY)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(stick));
        PayloadTypeRegistry.clientboundPlay().register(PortalInfoPayload.TYPE, PortalInfoPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SetPortalColorPayload.TYPE, SetPortalColorPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetPortalColorPayload.TYPE,
                (payload, context) -> setColor(context.player(), payload.pos(), payload.color()));
        PayloadTypeRegistry.serverboundPlay().register(SetPortalStylePayload.TYPE, SetPortalStylePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetPortalStylePayload.TYPE,
                (payload, context) -> setStyle(context.player(), payload.pos(), payload.surface(), payload.particle(),
                        payload.particleColor()));
        PayloadTypeRegistry.serverboundPlay().register(SetFrequencyPayload.TYPE, SetFrequencyPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetFrequencyPayload.TYPE,
                (payload, context) -> setFrequency(context.player(), payload.pos(), payload.code()));
        PayloadTypeRegistry.serverboundPlay().register(SetLabelPayload.TYPE, SetLabelPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SetFramePayload.TYPE, SetFramePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SetDestinationPayload.TYPE, SetDestinationPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetDestinationPayload.TYPE,
                (payload, context) -> setDestination(context.player(), payload.pos(), payload.mode(), payload.targets()));
        PayloadTypeRegistry.serverboundPlay().register(NamedPortalsPayload.TYPE, NamedPortalsPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(NamedPortalsPayload.TYPE, NamedPortalsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(NamedPortalsPayload.TYPE, (payload, context) -> {
            if (mayEdit(context.player(), payload.hub())) {
                ServerPlayNetworking.send(context.player(),
                        new NamedPortalsPayload(payload.hub(), Destinations.namedPortals(context.player().level().getServer())));
            }
        });
        PayloadTypeRegistry.clientboundPlay().register(HubOpenPayload.TYPE, HubOpenPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(HubSelectPayload.TYPE, HubSelectPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(HubSelectPayload.TYPE,
                (payload, context) -> Destinations.select(context.player(), payload.hub(), payload.index()));
        ServerPlayNetworking.registerGlobalReceiver(SetFramePayload.TYPE,
                (payload, context) -> setFrame(context.player(), payload.pos(), payload.block()));
        ServerPlayNetworking.registerGlobalReceiver(SetLabelPayload.TYPE, (payload, context) ->
                setLabel(context.player(), payload.pos(), payload.name(), payload.color(), payload.range(), payload.destination()));
    }

    public static Item stick() {
        return stick;
    }

    /** Sends the portal's data to the player, whose client then opens (or refreshes) the editor. */
    public static void open(ServerPlayer player, BlockPos pos) {
        open(player, pos, "");
    }

    private static void open(ServerPlayer player, BlockPos pos, String message) {
        Optional<PortalInfoPayload> info = info(player.level(), pos).map(i -> i.withMessage(message));
        if (info.isPresent() && ServerPlayNetworking.canSend(player, PortalInfoPayload.TYPE)) {
            ServerPlayNetworking.send(player, info.get());
        }
    }

    /**
     * The editor picked a colour. Checked like a block interaction: the player holds the Portal Stick, the block is in
     * reach and loaded and is a portal. Returns whether the portal was recoloured.
     */
    public static boolean setColor(ServerPlayer player, BlockPos pos, int colorIndex) {
        ServerLevel level = player.level();
        if (colorIndex < 0 || colorIndex >= PortalColor.values().length || !mayEdit(player, pos)) {
            return false;
        }
        PortalColors.recolorAndUnlink(level, pos, PortalColor.values()[colorIndex]);
        PortalLabels.refresh(level.getServer());
        open(player, pos);
        return true;
    }

    /** The editor picked surface and particles (owner request 2026-12-12); checked like a colour, free like every edit. */
    public static boolean setStyle(ServerPlayer player, BlockPos pos, int surface, int particle, int particleColor) {
        if (surface < 0 || surface >= PortalSurface.values().length || particle < 0 || particle >= PortalParticle.values().length
                || particleColor < 0 || particleColor >= PortalColor.values().length || !mayEdit(player, pos)) {
            return false;
        }
        PortalStyles.restyle(player.level(), pos, PortalSurface.values()[surface]);
        PortalStyles.setParticles(player.level(), pos, PortalParticle.values()[particle], particleColor);
        open(player, pos);
        return true;
    }

    /** The editor sets ({@code code} 0–9999) or removes ({@code code} -1) the portal's frequency; checked like a colour. */
    public static Frequencies.Result setFrequency(ServerPlayer player, BlockPos pos, int code) {
        ServerLevel level = player.level();
        if (code < -1 || code > FrequencyEntry.MAX || !mayEdit(player, pos)) {
            return Frequencies.Result.NO_PORTAL;
        }
        Frequencies.Result result = Frequencies.set(level, pos, code);
        if (result == Frequencies.Result.SET) {
            Destinations.remove(level, pos);
        }
        PortalLabels.refresh(level.getServer());
        open(player, pos, result == Frequencies.Result.IN_USE ? "true_portals.frequency.in_use" : "");
        return result;
    }

    /** The editor sets the portal's name tag (TP8c); an empty name without destination removes it. */
    public static boolean setLabel(ServerPlayer player, BlockPos pos, String name, String color, int range, boolean destination) {
        if (!mayEdit(player, pos)) {
            return false;
        }
        boolean done = PortalLabels.set(player.level(), pos, name, color, range, destination);
        open(player, pos, done ? "" : "true_portals.label.invalid");
        return done;
    }

    /**
     * The editor gives the portal another frame block (TP8d). Creative mode only for now: in survival it would turn
     * obsidian into any block for free (survival players get frames through blueprints later).
     */
    public static PortalFrames.Result setFrame(ServerPlayer player, BlockPos pos, String blockId) {
        if (!mayEdit(player, pos)) {
            return PortalFrames.Result.NO_PORTAL;
        }
        if (!player.getAbilities().instabuild) {
            open(player, pos, "true_portals.frame.creative_only");
            return PortalFrames.Result.NOT_ALLOWED;
        }
        Identifier id = Identifier.tryParse(blockId);
        Block block = id == null ? Blocks.AIR : BuiltInRegistries.BLOCK.getValue(id);
        PortalFrames.Result result = PortalFrames.change(player.level(), pos, block);
        open(player, pos, result == PortalFrames.Result.NOT_ALLOWED ? "true_portals.frame.not_allowed" : "");
        return result;
    }

    /**
     * The designer sets the destination (TP5a/TP6a): standard, a place (creative only – in survival it would be a free
     * teleport anywhere) or a network (portal targets for everyone, place targets in creative only).
     */
    public static boolean setDestination(ServerPlayer player, BlockPos pos, int modeIndex, List<Target> targets) {
        if (!mayEdit(player, pos) || modeIndex < 0 || modeIndex >= DestinationMode.values().length) {
            return false;
        }
        ServerLevel level = player.level();
        boolean creative = player.getAbilities().instabuild;
        DestinationMode mode = DestinationMode.of(modeIndex);
        boolean places = targets.stream().anyMatch(t -> !t.portal());
        boolean done;
        String message = "";
        if (places && !creative) {
            done = false;
            message = "true_portals.destination.creative_only";
        } else {
            done = switch (mode) {
                case STANDARD -> Destinations.setStandard(level, pos);
                case POSITION -> targets.size() == 1 && Destinations.setPlace(level, pos, targets.get(0));
                case NETWORK -> Destinations.setNetwork(level, pos, targets);
                case FREQUENCY -> false;
            };
            if (!done) {
                message = "true_portals.destination.invalid";
            }
        }
        PortalLabels.refresh(level.getServer());
        open(player, pos, message);
        return done;
    }

    /** The place (one entry) or the hub's targets with current names, for the designer. */
    private static List<Target> destinationTargets(ServerLevel level, BlockPos pos) {
        Optional<DestinationEntry> entry = Destinations.of(level, pos);
        if (entry.isEmpty()) {
            return List.of();
        }
        if (entry.get().destinationMode() == DestinationMode.POSITION) {
            return entry.get().place().map(List::of).orElse(List.of());
        }
        return entry.get().targets().stream().map(t -> Destinations.withCurrentName(level.getServer(), t)).toList();
    }

    /** Portal Stick in a hand, block loaded, in reach and a portal. */
    private static boolean mayEdit(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        return holdsStick(player) && level.isLoaded(pos) && player.isWithinBlockInteractionRange(pos, 1.0)
                && level.getBlockState(pos).getBlock() instanceof NetherPortalBlock;
    }

    private static boolean holdsStick(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(stick) || player.getItemInHand(InteractionHand.OFF_HAND).is(stick);
    }

    /** What the editor shows about the portal at {@code pos}; empty if there is no portal. */
    public static Optional<PortalInfoPayload> info(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof NetherPortalBlock)) {
            return Optional.empty();
        }
        Block block = state.getBlock();
        Optional<PortalBox> found = PortalBox.find((x, y, z) -> level.getBlockState(new BlockPos(x, y, z)).is(block),
                pos.getX(), pos.getY(), pos.getZ());
        if (found.isEmpty()) {
            return Optional.empty();
        }
        PortalBox box = found.get();
        boolean lying = LyingPortals.is(state);
        int sizeX = box.maxX() - box.minX() + 1;
        int sizeY = box.maxY() - box.minY() + 1;
        int sizeZ = box.maxZ() - box.minZ() + 1;
        int width = lying ? sizeX : Math.max(sizeX, sizeZ);
        int height = lying ? sizeZ : sizeY;
        int blocks = 0;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (level.getBlockState(p).is(block)) {
                blocks++;
            }
        }
        byte[] mask = new byte[(width * height + 7) / 8];
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (level.getBlockState(p).is(block)) {
                int u = lying || sizeZ == 1 ? p.getX() - box.minX() : p.getZ() - box.minZ();
                int v = lying ? box.maxZ() - p.getZ() : p.getY() - box.minY();
                int bit = v * width + u;
                mask[bit / 8] |= (byte) (1 << (bit % 8));
            }
        }
        String frameBlock = BuiltInRegistries.BLOCK.getKey(PortalFrames.frameOf(level, pos)).toString();
        PortalsConfig config = TruePortals.config();
        Optional<FixedLink> link = lying ? Optional.empty() : FixedPortalLinks.linkOf(level, pos);
        String targetDimension = link.map(FixedLink::targetDimension).orElse("");
        BlockPos target = link.map(l -> BlockPos.of(l.targetPos())).orElse(BlockPos.ZERO);
        boolean works = link.map(l -> FixedPortalLinks.works(level.getServer(), l)).orElse(false);
        boolean linked = !lying && FixedPortalLinks.isLinked(level, pos);
        Optional<FrequencyEntry> frequency = Frequencies.of(level, pos);
        Optional<FrequencyEntry> partner = frequency.flatMap(f -> Frequencies.partner(level, f));
        Optional<PortalLabel> label = PortalLabels.of(level, pos);
        Optional<ParticleStyle> particles = PortalStyles.particlesOf(level, pos);
        return Optional.of(new PortalInfoPayload(pos.immutable(), level.dimension().identifier().toString(), lying, width, height,
                blocks, PortalColors.colorOf(state).ordinal(), config.smartReturn(), config.fixedLinks(), targetDimension, target,
                works, linked, frequency.map(FrequencyEntry::code).orElse(-1), partner.map(FrequencyEntry::dimension).orElse(""),
                partner.map(p -> BlockPos.of(p.anchor())).orElse(BlockPos.ZERO), label.map(PortalLabel::name).orElse(""),
                label.map(PortalLabel::color).orElse(PortalLabel.WHITE), label.map(PortalLabel::range).orElse(PortalLabel.DEFAULT_RANGE),
                label.map(PortalLabel::destination).orElse(false), frameBlock, mask, Destinations.mode(level, pos).ordinal(),
                destinationTargets(level, pos), PortalStyles.surfaceOf(state).ordinal(),
                particles.map(ParticleStyle::particle).orElse(PortalStyles.surfaceOf(state).preset().ordinal()),
                particles.map(ParticleStyle::color).orElse(PortalStyles.ORIGINAL), ""));
    }
}

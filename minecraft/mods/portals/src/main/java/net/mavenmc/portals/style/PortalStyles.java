package net.mavenmc.portals.style;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.config.PortalsConfig;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.link.PortalBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Look and particles of a portal (owner request 2026-12-12). The look (nether, water, lava, end) is a block-state
 * property of the nether portal block and the lying portal, like the colour. Particle and particle colour are saved data
 * per portal ({@link ParticleStyleData}) that the server sends to the players of each dimension – as block-state
 * properties they would multiply the block's states. Portals without own particle settings show the look's preset in
 * the portal colour.
 */
public final class PortalStyles {
    public static final EnumProperty<PortalSurface> SURFACE = EnumProperty.create("portal_surface", PortalSurface.class);
    /** Particle colour "like the portal". */
    public static final int SAME_COLOR = -1;

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int INTERVAL = 40;
    private static final Map<String, List<PortalParticlesPayload.Entry>> SENT = new HashMap<>();
    /** The particle settings of the dimension the local player is in (client thread; set by the client mod). */
    public static volatile List<PortalParticlesPayload.Entry> clientEntries = List.of();

    private static PortalSurface travellingSurface = PortalSurface.NETHER;
    private static ParticleStyle travellingParticles;

    private PortalStyles() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(PortalParticlesPayload.TYPE, PortalParticlesPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % INTERVAL == 7) {
                refresh(server);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendTo(handler.getPlayer()));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> sendTo(player));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> SENT.clear());
    }

    // ---- packed style (designer payloads and blueprints) ----

    /** Look, particle and particle colour in one number; 0 = nether look, automatic particles, like the portal colour. */
    public static int pack(PortalSurface surface, PortalParticle particle, int particleColor) {
        return surface.ordinal() * 4096 + (particleColor + 1) * 64 + particle.ordinal();
    }

    public static PortalSurface surfaceOf(int style) {
        return PortalSurface.values()[Math.floorMod(style / 4096, PortalSurface.values().length)];
    }

    public static PortalParticle particleOf(int style) {
        return PortalParticle.values()[Math.floorMod(style % 64, PortalParticle.values().length)];
    }

    public static int particleColorOf(int style) {
        int color = (style / 64) % 64 - 1;
        return color < SAME_COLOR || color >= PortalColor.values().length ? SAME_COLOR : color;
    }

    // ---- look (block state) ----

    public static PortalSurface surfaceOf(BlockState state) {
        return state.hasProperty(SURFACE) ? state.getValue(SURFACE) : PortalSurface.NETHER;
    }

    public static BlockState withSurface(BlockState state, PortalSurface surface) {
        return state.hasProperty(SURFACE) ? state.setValue(SURFACE, surface) : state;
    }

    /** Gives every connected block of the portal at {@code pos} the look; returns how many blocks were changed. */
    public static int restyle(LevelAccessor level, BlockPos pos, PortalSurface surface) {
        BlockState start = level.getBlockState(pos);
        if (!start.hasProperty(SURFACE)) {
            return 0;
        }
        Block block = start.getBlock();
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        seen.add(pos.asLong());
        queue.enqueue(pos.asLong());
        int changed = 0;
        while (!queue.isEmpty()) {
            BlockPos current = BlockPos.of(queue.dequeueLong());
            BlockState state = level.getBlockState(current);
            if (state.getValue(SURFACE) != surface) {
                level.setBlock(current, state.setValue(SURFACE, surface), FLAGS);
                changed++;
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (seen.size() < PortalsConfig.MAX_PORTAL_SIZE_LIMIT && seen.add(next.asLong()) && level.getBlockState(next).is(block)) {
                    queue.enqueue(next.asLong());
                }
            }
        }
        return changed;
    }

    /** Look, particle and particle colour of a packed style for the portal at {@code inside}. */
    public static void apply(ServerLevel level, BlockPos inside, int style) {
        restyle(level, inside, surfaceOf(style));
        setParticles(level, inside, particleOf(style), particleColorOf(style));
    }

    // ---- particles (saved data) ----

    public static Optional<ParticleStyle> particlesOf(ServerLevel level, BlockPos pos) {
        Optional<PortalBox> box = Frequencies.box(level, pos);
        if (box.isEmpty()) {
            return Optional.empty();
        }
        String dim = key(level.dimension());
        return ParticleStyleData.get(level.getServer()).styles().stream()
                .filter(s -> s.dimension().equals(dim) && s.box().overlaps(box.get())).findFirst();
    }

    /** Sets the portal's particle and particle colour (automatic + like the portal removes the entry). */
    public static boolean setParticles(ServerLevel level, BlockPos pos, PortalParticle particle, int color) {
        Optional<PortalBox> box = Frequencies.box(level, pos);
        if (box.isEmpty() || color < SAME_COLOR || color >= PortalColor.values().length) {
            return false;
        }
        ParticleStyleData data = ParticleStyleData.get(level.getServer());
        String dim = key(level.dimension());
        data.styles().removeIf(s -> s.dimension().equals(dim) && s.box().overlaps(box.get()));
        if (particle != PortalParticle.AUTO || color != SAME_COLOR) {
            data.styles().add(new ParticleStyle(dim, box.get(), pos.asLong(), particle.ordinal(), color));
        }
        data.setDirty();
        refresh(level.getServer());
        return true;
    }

    /** Drops the settings of destroyed portals and tells the clients about changes. */
    public static void refresh(MinecraftServer server) {
        ParticleStyleData data = ParticleStyleData.get(server);
        if (data.styles().isEmpty() && SENT.isEmpty()) {
            return;
        }
        Map<String, List<PortalParticlesPayload.Entry>> now = new HashMap<>();
        for (ParticleStyle style : new ArrayList<>(data.styles())) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(style.dimension())));
            BlockPos anchor = BlockPos.of(style.anchor());
            if (level != null && level.isLoaded(anchor) && !(level.getBlockState(anchor).getBlock() instanceof NetherPortalBlock)) {
                data.styles().remove(style);
                data.setDirty();
                continue;
            }
            now.computeIfAbsent(style.dimension(), d -> new ArrayList<>())
                    .add(new PortalParticlesPayload.Entry(style.box(), style.particle(), style.color()));
        }
        for (ServerLevel level : server.getAllLevels()) {
            String dim = key(level.dimension());
            List<PortalParticlesPayload.Entry> list = now.getOrDefault(dim, List.of());
            if (!list.equals(SENT.getOrDefault(dim, List.of()))) {
                SENT.put(dim, list);
                for (ServerPlayer player : level.players()) {
                    send(player, list);
                }
            }
        }
    }

    private static void sendTo(ServerPlayer player) {
        send(player, SENT.getOrDefault(key(player.level().dimension()), List.of()));
    }

    private static void send(ServerPlayer player, List<PortalParticlesPayload.Entry> entries) {
        if (ServerPlayNetworking.canSend(player, PortalParticlesPayload.TYPE)) {
            ServerPlayNetworking.send(player, new PortalParticlesPayload(entries));
        }
    }

    /** What a portal block shows (client): the particle (automatic resolved) and the colour to tint it with. */
    public record Shown(PortalParticle particle, PortalColor color) {
    }

    public static Shown shown(BlockState state, BlockPos pos) {
        PortalParticle particle = PortalParticle.AUTO;
        int color = SAME_COLOR;
        for (PortalParticlesPayload.Entry entry : clientEntries) {
            PortalBox b = entry.box();
            if (pos.getX() >= b.minX() && pos.getX() <= b.maxX() && pos.getY() >= b.minY() && pos.getY() <= b.maxY()
                    && pos.getZ() >= b.minZ() && pos.getZ() <= b.maxZ()) {
                particle = PortalParticle.values()[Math.floorMod(entry.particle(), PortalParticle.values().length)];
                color = entry.color();
                break;
            }
        }
        return new Shown(particle == PortalParticle.AUTO ? surfaceOf(state).preset() : particle,
                color == SAME_COLOR ? PortalColors.colorOf(state) : PortalColor.values()[color]);
    }

    // ---- travelling: a portal built at the destination takes the look and particles of the entry portal ----

    public static void startJourney(Level level, BlockPos entry) {
        travellingSurface = surfaceOf(level.getBlockState(entry));
        travellingParticles = level instanceof ServerLevel server ? particlesOf(server, entry).orElse(null) : null;
    }

    public static void endJourney() {
        travellingSurface = PortalSurface.NETHER;
        travellingParticles = null;
    }

    public static void styleCreatedPortal(LevelAccessor level, BlockPos inside) {
        if (travellingSurface != PortalSurface.NETHER) {
            restyle(level, inside, travellingSurface);
        }
        if (travellingParticles != null && level instanceof ServerLevel server) {
            setParticles(server, inside, travellingParticles.particleType(), travellingParticles.color());
        }
    }

    private static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }
}

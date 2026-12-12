package net.mavenmc.portals.label;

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
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.frequency.FrequencyEntry;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.mixin.DisplayAccessor;
import net.mavenmc.portals.mixin.TextDisplayAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Portal name tags (TP8c, owner request 2026-12-12). A tag with a range is a vanilla text display entity floating above
 * the portal (every client draws it, view range = range / 64 of the entity render distance); a tag "only when aimed at"
 * has no entity and is drawn by the client under the crosshair. Every {@link #INTERVAL} ticks the tags in loaded areas
 * are brought up to date (colour, destination, destroyed portals); setting entity data that did not change sends
 * nothing, so this is cheap.
 */
public final class PortalLabels {
    /** Tag of the text display entities that belong to True Portals. */
    public static final String ENTITY_TAG = "true_portals.label";
    static final int INTERVAL = 40;
    private static final Map<String, List<AimLabelsPayload.Entry>> SENT = new HashMap<>();

    private PortalLabels() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(AimLabelsPayload.TYPE, AimLabelsPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % INTERVAL == 0) {
                refresh(server);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendAimLabels(handler.getPlayer()));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> sendAimLabels(player));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> SENT.clear());
    }

    /** The tag of the portal at this block. */
    public static Optional<PortalLabel> of(ServerLevel level, BlockPos pos) {
        Optional<PortalBox> box = Frequencies.box(level, pos);
        if (box.isEmpty()) {
            return Optional.empty();
        }
        String dim = key(level.dimension());
        return PortalLabelData.get(level.getServer()).labels().stream()
                .filter(l -> l.dimension().equals(dim) && l.box().overlaps(box.get())).findFirst();
    }

    /** Sets the portal's tag, or removes it when the name is empty and no destination is shown. Returns false if invalid. */
    public static boolean set(ServerLevel level, BlockPos pos, String name, String color, int range, boolean destination) {
        Optional<PortalBox> box = Frequencies.box(level, pos);
        String trimmed = name.strip();
        boolean remove = trimmed.isEmpty() && !destination;
        if (box.isEmpty() || (!remove && !PortalLabel.valid(trimmed, color, range, destination))) {
            return false;
        }
        PortalLabelData data = PortalLabelData.get(level.getServer());
        String dim = key(level.dimension());
        List<PortalLabel> removed = new ArrayList<>();
        data.labels().removeIf(l -> {
            boolean same = l.dimension().equals(dim) && l.box().overlaps(box.get());
            if (same) {
                removed.add(l);
            }
            return same;
        });
        removed.forEach(l -> removeDisplays(level, l));
        if (!remove) {
            data.labels().add(new PortalLabel(dim, box.get(), pos.asLong(), trimmed, color, range, destination,
                    LyingPortals.is(level.getBlockState(pos))));
        }
        data.setDirty();
        refresh(level.getServer());
        return true;
    }

    /** Brings every tag in a loaded area up to date and tells the clients about changed "aim" tags. */
    public static void refresh(MinecraftServer server) {
        PortalLabelData data = PortalLabelData.get(server);
        if (data.labels().isEmpty() && SENT.isEmpty()) {
            return;
        }
        Map<String, List<AimLabelsPayload.Entry>> aim = new HashMap<>();
        boolean changed = false;
        for (PortalLabel label : new ArrayList<>(data.labels())) {
            ServerLevel level = server.getLevel(dimension(label.dimension()));
            if (level == null) {
                continue;
            }
            BlockPos anchor = BlockPos.of(label.anchor());
            if (!level.isLoaded(anchor)) {
                if (label.onlyWhenAimed()) {
                    aim.computeIfAbsent(label.dimension(), d -> new ArrayList<>()).add(new AimLabelsPayload.Entry(label.box(), text(level, label), label.lying()));
                }
                continue;
            }
            if (!(level.getBlockState(anchor).getBlock() instanceof NetherPortalBlock)) {
                // Destroyed portal: its tag goes with it.
                data.labels().remove(label);
                removeDisplays(level, label);
                changed = true;
                continue;
            }
            LabelText text = text(level, label);
            if (label.onlyWhenAimed()) {
                removeDisplays(level, label);
                aim.computeIfAbsent(label.dimension(), d -> new ArrayList<>()).add(new AimLabelsPayload.Entry(label.box(), text, label.lying()));
            } else {
                updateDisplay(level, label, text);
            }
        }
        if (changed) {
            data.setDirty();
        }
        for (ServerLevel level : server.getAllLevels()) {
            String dim = key(level.dimension());
            List<AimLabelsPayload.Entry> now = aim.getOrDefault(dim, List.of());
            if (!now.equals(SENT.getOrDefault(dim, List.of()))) {
                SENT.put(dim, now);
                for (ServerPlayer player : level.players()) {
                    send(player, now);
                }
            }
        }
    }

    /** The visible text of a tag: its name, or "→" and the destination. */
    public static LabelText text(ServerLevel level, PortalLabel label) {
        int rgb = LabelText.rgb(label.color(), PortalColors.colorOf(level.getBlockState(BlockPos.of(label.anchor()))));
        if (!label.destination()) {
            return new LabelText(label.name(), "", false, rgb);
        }
        BlockPos anchor = BlockPos.of(label.anchor());
        Optional<FrequencyEntry> own = level.isLoaded(anchor) ? Frequencies.of(level, anchor) : Optional.empty();
        if (own.isPresent()) {
            Optional<FrequencyEntry> partner = Frequencies.partner(level, own.get());
            if (partner.isEmpty()) {
                return new LabelText("", "true_portals.label.no_destination", true, rgb);
            }
            String partnerName = PortalLabelData.get(level.getServer()).labels().stream()
                    .filter(l -> l.dimension().equals(partner.get().dimension()) && l.box().overlaps(partner.get().box()) && !l.name().isEmpty())
                    .map(PortalLabel::name).findFirst().orElse("");
            return new LabelText(partnerName, dimensionKey(partner.get().dimension()), true, rgb);
        }
        String target = level.dimension() == Level.NETHER ? "minecraft:overworld"
                : level.dimension() == Level.OVERWORLD ? "minecraft:the_nether" : "";
        return new LabelText("", target.isEmpty() ? "true_portals.label.no_destination" : dimensionKey(target), true, rgb);
    }

    /** Translation key of a dimension's name (the three vanilla ones; others show their id). */
    public static String dimensionKey(String id) {
        return switch (id) {
            case "minecraft:overworld" -> "true_portals.editor.dimension.overworld";
            case "minecraft:the_nether" -> "true_portals.editor.dimension.nether";
            case "minecraft:the_end" -> "true_portals.editor.dimension.end";
            default -> id;
        };
    }

    private static void sendAimLabels(ServerPlayer player) {
        send(player, SENT.getOrDefault(key(player.level().dimension()), List.of()));
    }

    private static void send(ServerPlayer player, List<AimLabelsPayload.Entry> labels) {
        if (ServerPlayNetworking.canSend(player, AimLabelsPayload.TYPE)) {
            ServerPlayNetworking.send(player, new AimLabelsPayload(labels));
        }
    }

    /** Where the floating text hangs: in the middle of the portal (owner feedback 2026-12-12), like an entity's name tag. */
    static Vec3 position(PortalLabel label) {
        return position(label.box(), label.lying());
    }

    /** Where the first version hung the text (above the top frame); used to take old tags over. */
    private static Vec3 legacyPosition(PortalLabel label) {
        PortalBox b = label.box();
        return new Vec3((b.minX() + b.maxX() + 1) / 2.0, label.lying() ? b.minY() + 1.6 : b.maxY() + 2.3, (b.minZ() + b.maxZ() + 1) / 2.0);
    }

    /** Same position for a box (also used by the client for tags shown only when aimed at). */
    public static Vec3 position(PortalBox b, boolean lying) {
        double x = (b.minX() + b.maxX() + 1) / 2.0;
        double z = (b.minZ() + b.maxZ() + 1) / 2.0;
        return new Vec3(x, lying ? b.minY() + 0.9 : (b.minY() + b.maxY() + 1) / 2.0, z);
    }

    private static void updateDisplay(ServerLevel level, PortalLabel label, LabelText text) {
        Vec3 pos = position(label);
        List<Display.TextDisplay> found = new ArrayList<>(displays(level, pos));
        // Tags of the first version hung above the portal: take them over (moved to the middle).
        found.addAll(displays(level, legacyPosition(label)));
        Display.TextDisplay display;
        if (found.isEmpty()) {
            display = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
            display.setPos(pos);
            display.addTag(ENTITY_TAG);
            ((DisplayAccessor) display).truePortals$setBillboard(Display.BillboardConstraints.CENTER);
            level.addFreshEntity(display);
        } else {
            display = found.get(0);
            display.setPos(pos);
            for (int i = 1; i < found.size(); i++) {
                if (found.get(i) != display) {
                    found.get(i).discard();
                }
            }
        }
        ((TextDisplayAccessor) display).truePortals$setText(text.component());
        // No background box, only a text shadow: the box hid the translucent portal behind it (owner feedback 2026-12-12).
        ((TextDisplayAccessor) display).truePortals$setBackgroundColor(0);
        // Shadow; "see through" so the text in the portal's middle is not hidden by the translucent portal surface.
        ((TextDisplayAccessor) display).truePortals$setFlags((byte) (Display.TextDisplay.FLAG_SHADOW | Display.TextDisplay.FLAG_SEE_THROUGH));
        ((DisplayAccessor) display).truePortals$setViewRange(label.range() / 64.0F);
    }

    private static void removeDisplays(ServerLevel level, PortalLabel label) {
        if (level.isLoaded(BlockPos.of(label.anchor()))) {
            displays(level, position(label)).forEach(Display.TextDisplay::discard);
            displays(level, legacyPosition(label)).forEach(Display.TextDisplay::discard);
        }
    }

    private static List<Display.TextDisplay> displays(ServerLevel level, Vec3 pos) {
        return level.getEntitiesOfClass(Display.TextDisplay.class, AABB.ofSize(pos, 1.0, 1.0, 1.0),
                d -> d.entityTags().contains(ENTITY_TAG));
    }

    private static ResourceKey<Level> dimension(String id) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.parse(id));
    }

    private static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }
}

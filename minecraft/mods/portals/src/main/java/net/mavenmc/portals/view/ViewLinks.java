package net.mavenmc.portals.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.frequency.FrequencyData;
import net.mavenmc.portals.frequency.FrequencyEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Portal view feasibility test (owner 2026-12-12): tells the clients which portals can show their other end. For the
 * test only portals paired by a frequency in the same dimension (both ends are loaded around the player); other
 * dimensions and seamless travel come only if the test convinces.
 */
public final class ViewLinks {
    private static final int INTERVAL = 20;
    private static final Map<String, List<ViewLinksPayload.Link>> SENT = new HashMap<>();

    private ViewLinks() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ViewLinksPayload.TYPE, ViewLinksPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % INTERVAL == 3) {
                refresh(server);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(handler.getPlayer(),
                SENT.getOrDefault(handler.getPlayer().level().dimension().identifier().toString(), List.of())));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> send(player,
                SENT.getOrDefault(destination.dimension().identifier().toString(), List.of())));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> SENT.clear());
    }

    /** The link whose near portal contains {@code pos} (as last worked out, at most a second old), or null. */
    public static ViewLinksPayload.Link find(ServerLevel level, net.minecraft.core.BlockPos pos) {
        for (ViewLinksPayload.Link link : SENT.getOrDefault(level.dimension().identifier().toString(), List.of())) {
            if (ViewPortals.inside(link.from(), pos)) {
                return link;
            }
        }
        return null;
    }

    /** Same-dimension frequency pairs, both directions. */
    public static void refresh(MinecraftServer server) {
        Map<String, List<ViewLinksPayload.Link>> now = new HashMap<>();
        List<FrequencyEntry> entries = FrequencyData.get(server).entries();
        for (FrequencyEntry a : entries) {
            for (FrequencyEntry b : entries) {
                if (a != b && a.code() == b.code() && a.dimension().equals(b.dimension())) {
                    now.computeIfAbsent(a.dimension(), d -> new ArrayList<>()).add(new ViewLinksPayload.Link(a.box(), b.box()));
                }
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            String dim = level.dimension().identifier().toString();
            List<ViewLinksPayload.Link> list = now.getOrDefault(dim, List.of());
            if (!list.equals(SENT.getOrDefault(dim, List.of()))) {
                SENT.put(dim, list);
                for (ServerPlayer player : level.players()) {
                    send(player, list);
                }
            }
        }
    }

    private static void send(ServerPlayer player, List<ViewLinksPayload.Link> links) {
        if (ServerPlayNetworking.canSend(player, ViewLinksPayload.TYPE)) {
            ServerPlayNetworking.send(player, new ViewLinksPayload(links));
        }
    }
}

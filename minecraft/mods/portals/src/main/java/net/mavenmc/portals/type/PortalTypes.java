package net.mavenmc.portals.type;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.mavenmc.portals.TruePortals;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/**
 * The portal types of the loaded datapacks (TP4). The registry {@code true_portals:portal_type} is a datapack registry,
 * like True Combat's weapon types; it is sent to clients only when it has entries, so servers without portal types still
 * accept players without the mod. When the server starts, every type is checked against the game: a type whose blocks,
 * item, fluid or dimensions do not exist (e.g. the mod that adds the dimension is missing) is skipped with a log line.
 */
public final class PortalTypes {
    public static final ResourceKey<Registry<PortalType>> REGISTRY = ResourceKey.createRegistryKey(TruePortals.id("portal_type"));

    /** A checked portal type with its ids resolved. */
    public record Usable(Identifier id, PortalType type, Set<Block> frames, Set<ResourceKey<Level>> from, ResourceKey<Level> to) {
    }

    private static volatile List<Usable> usable = List.of();

    private PortalTypes() {
    }

    public static void register() {
        DynamicRegistries.registerSynced(REGISTRY, PortalType.CODEC, DynamicRegistries.SyncOption.SKIP_WHEN_EMPTY);
        ServerLifecycleEvents.SERVER_STARTED.register(PortalTypes::check);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> usable = List.of());
    }

    /** The portal types that passed the check on this server. */
    public static List<Usable> usable() {
        return usable;
    }

    static void check(MinecraftServer server) {
        Registry<PortalType> registry = server.registryAccess().lookupOrThrow(REGISTRY);
        List<Holder.Reference<PortalType>> all = registry.listElements().toList();
        List<Usable> checked = new ArrayList<>();
        for (Holder.Reference<PortalType> holder : all) {
            Identifier id = holder.key().identifier();
            PortalType type = holder.value();
            String problem = problem(server, type);
            if (problem != null) {
                TruePortals.LOGGER.warn("[{}] Portal type {} skipped: {}", TruePortals.MOD_ID, id, problem);
                continue;
            }
            Set<Block> frames = new HashSet<>();
            type.frame().forEach(block -> frames.add(BuiltInRegistries.BLOCK.getValue(block)));
            Set<ResourceKey<Level>> from = new HashSet<>();
            type.from().forEach(dim -> from.add(dimension(dim)));
            checked.add(new Usable(id, type, Set.copyOf(frames), Set.copyOf(from), dimension(type.to())));
        }
        usable = List.copyOf(checked);
        if (!all.isEmpty()) {
            TruePortals.LOGGER.info("[{}] {} of {} portal types usable.", TruePortals.MOD_ID, checked.size(), all.size());
        }
    }

    /** Why a type cannot be used on this server, or {@code null} if it can. */
    private static String problem(MinecraftServer server, PortalType type) {
        for (Identifier block : type.frame()) {
            if (BuiltInRegistries.BLOCK.getValue(block) == Blocks.AIR) {
                return "unknown frame block " + block;
            }
        }
        for (Identifier dim : type.from()) {
            if (server.getLevel(dimension(dim)) == null) {
                return "unknown start dimension " + dim;
            }
        }
        if (server.getLevel(dimension(type.to())) == null) {
            return "unknown target dimension " + type.to();
        }
        PortalType.Ignition ignition = type.ignition();
        if (ignition.item().isPresent() && BuiltInRegistries.ITEM.getValue(ignition.item().get()) == Items.AIR) {
            return "unknown ignition item " + ignition.item().get();
        }
        if (ignition.fluid().isPresent() && BuiltInRegistries.FLUID.getValue(ignition.fluid().get()) == Fluids.EMPTY) {
            return "unknown ignition fluid " + ignition.fluid().get();
        }
        return null;
    }

    private static ResourceKey<Level> dimension(Identifier id) {
        return ResourceKey.create(Registries.DIMENSION, id);
    }
}

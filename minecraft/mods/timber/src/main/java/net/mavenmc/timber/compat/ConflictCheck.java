package net.mavenmc.timber.compat;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.timber.TrueTimber;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * Warns when another tree-felling mod is installed (spec T15): two mods felling the same tree lead to doubled
 * drops or broken trees. The server log gets a warning at start; operators get a chat note when they join.
 */
public final class ConflictCheck {
    /** Mod ids of known tree-felling mods and their display names. */
    static final Map<String, String> KNOWN = Map.of(
            "fallingtree", "FallingTree",
            "treechop", "HT's TreeChop",
            "timber", "Timber",
            "veinminer", "VeinMiner (tree group)",
            "fallingtrees", "Panda's Falling Trees",
            "enhanced_falling_trees", "Enhanced Falling Trees");

    private ConflictCheck() {
    }

    /** Display names of the installed conflicting mods, sorted. */
    static List<String> find(Predicate<String> isLoaded) {
        return KNOWN.entrySet().stream()
                .filter(entry -> isLoaded.test(entry.getKey()))
                .map(Map.Entry::getValue)
                .sorted()
                .toList();
    }

    public static void register() {
        List<String> conflicts = find(FabricLoader.getInstance()::isModLoaded);
        if (conflicts.isEmpty()) {
            return;
        }
        ServerLifecycleEvents.SERVER_STARTED.register(server -> TrueTimber.LOGGER.warn(
                "[{}] Other tree-felling mod(s) installed: {}. Use only one of them.", TrueTimber.MOD_ID, conflicts));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(handler.getPlayer().createCommandSourceStack())) {
                handler.getPlayer().sendSystemMessage(Component.translatable("true_timber.message.conflict", join(conflicts))
                        .withStyle(ChatFormatting.YELLOW));
            }
        });
    }

    private static String join(Collection<String> names) {
        return String.join(", ", names);
    }
}

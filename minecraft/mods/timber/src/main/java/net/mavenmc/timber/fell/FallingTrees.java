package net.mavenmc.timber.fell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/**
 * Runs the falling-tree animations on the server tick. Limits keep the cost bounded: at most
 * {@link #MAX_ACTIVE} trees fall at once and each animated tree has at most {@link #MAX_BLOCKS} blocks;
 * otherwise the tree breaks instantly.
 */
public final class FallingTrees {
    public static final int MAX_ACTIVE = 8;
    public static final int MAX_BLOCKS = 600;
    private static final List<FallingTree> ACTIVE = new ArrayList<>();
    /** Display entities of running animations (to tell them apart from leftovers loaded from disk). */
    private static final Set<Entity> OWNED = Collections.newSetFromMap(new IdentityHashMap<>());

    private FallingTrees() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> ACTIVE.removeIf(tree -> !tree.tick()));
        // Finish running animations when the server stops, so no display entities are saved with the world.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ACTIVE.forEach(FallingTree::land);
            ACTIVE.clear();
        });
        // Leftovers after a crash: displays of ours that are loaded from disk are removed.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Display.BlockDisplay && entity.entityTags().contains(FallingTree.ENTITY_TAG)
                    && !OWNED.contains(entity)) {
                entity.discard();
            }
        });
    }

    static boolean canStart(int blocks) {
        return ACTIVE.size() < MAX_ACTIVE && blocks <= MAX_BLOCKS;
    }

    static void start(FallingTree tree) {
        ACTIVE.add(tree);
    }

    static void track(Entity display) {
        OWNED.add(display);
    }

    static void untrack(Entity display) {
        OWNED.remove(display);
    }
}

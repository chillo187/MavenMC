package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.design.BlueprintGhostsPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The frame blocks still missing in the blueprints of the player's dimension (sent by the server), drawn as ghosts. */
final class BlueprintGhosts {
    /** Blueprint blue: ghosts are tinted light blue, the classic blueprint look. */
    private static final int TINT = 0x9CC8FF;
    private static List<GhostRenderer.Ghost> ghosts = List.of();

    private BlueprintGhosts() {
    }

    static void accept(BlueprintGhostsPayload payload) {
        List<GhostRenderer.Ghost> list = new ArrayList<>(payload.ghosts().size());
        for (BlueprintGhostsPayload.Ghost ghost : payload.ghosts()) {
            Identifier id = Identifier.tryParse(ghost.block());
            Block block = id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
            list.add(new GhostRenderer.Ghost(ghost.pos(), block.defaultBlockState(), TINT, 0.55F));
        }
        ghosts = List.copyOf(list);
    }

    static void clear() {
        ghosts = List.of();
    }

    static List<GhostRenderer.Ghost> ghosts() {
        return ghosts;
    }
}

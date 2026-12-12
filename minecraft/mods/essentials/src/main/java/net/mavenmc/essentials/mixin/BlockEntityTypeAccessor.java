package net.mavenmc.essentials.mixin;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Mixin justification: the chiseled bookshelves of every wood (package B5) use vanilla's chiseled bookshelf block entity,
 * which only accepts the blocks it was registered with; the set is fixed at registration and has no Fabric API hook here.
 */
@Mixin(BlockEntityType.class)
public interface BlockEntityTypeAccessor {
    @Accessor("validBlocks")
    Set<Block> trueEssentials$validBlocks();

    @Mutable
    @Accessor("validBlocks")
    void trueEssentials$setValidBlocks(Set<Block> blocks);
}

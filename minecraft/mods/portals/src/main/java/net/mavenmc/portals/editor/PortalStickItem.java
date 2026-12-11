package net.mavenmc.portals.editor;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.NetherPortalBlock;

/**
 * The Portal Stick (TP8a, owner decision 2026-12-11: creative inventory only, no recipe). Right-click on a portal opens
 * the portal editor; on any other block it does nothing.
 */
public class PortalStickItem extends Item {
    public PortalStickItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof NetherPortalBlock)) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            PortalEditor.open(player, context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }
}

package net.mavenmc.backpacks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** The Tool Belt: nine tools, worn in the belt slot or installed in the tool belt bay. */
public class ToolBeltItem extends ModuleItem {
    public ToolBeltItem(Properties properties) {
        super(properties);
    }

    @Override
    public BackpackModule module() {
        return BackpackModule.TOOL_BELT;
    }

    @Override
    public boolean mayHold(ItemStack stack) {
        return ToolBelt.mayHold(stack);
    }

    @Override
    protected boolean equip(ServerPlayer player, InteractionHand hand) {
        return BeltSlot.equipFromHand(player, hand);
    }

    @Override
    protected String emptyDescription() {
        return "item.true_backpacks.tool_belt.empty.description";
    }
}

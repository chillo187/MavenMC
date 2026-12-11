package net.mavenmc.backpacks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** The Quiver: nine stacks of arrows, worn in the back slot or installed in the quiver bay. */
public class QuiverItem extends ModuleItem {
    public QuiverItem(Properties properties) {
        super(properties);
    }

    @Override
    public BackpackModule module() {
        return BackpackModule.QUIVER;
    }

    @Override
    public boolean mayHold(ItemStack stack) {
        return Quiver.mayHold(stack);
    }

    @Override
    protected boolean equip(ServerPlayer player, InteractionHand hand) {
        return BackSlot.equipFromHand(player, hand);
    }

    @Override
    protected String emptyDescription() {
        return "item.true_backpacks.quiver.empty.description";
    }
}

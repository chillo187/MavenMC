package net.mavenmc.essentials.client.shulker;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.gui.ItemSlotMouseAction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2i;

/** The mouse wheel over a box selects the stack that comes out next, like vanilla does for bundles. */
public final class BoxWheel implements ItemSlotMouseAction {
    private final ScrollWheelHandler wheel = new ScrollWheelHandler();

    @Override
    public boolean matches(Slot slot) {
        return BoxClient.handlesWheel(slot.getItem());
    }

    @Override
    public boolean onMouseScrolled(double x, double y, int slot, ItemStack stack) {
        NonNullList<ItemStack> items = BoxClient.contents(stack);
        IntList filled = new IntArrayList();
        for (int i = 0; items != null && i < items.size(); i++) {
            if (!items.get(i).isEmpty()) {
                filled.add(i);
            }
        }
        Vector2i scrolled = wheel.onMouseScroll(x, y);
        int amount = scrolled.y == 0 ? -scrolled.x : scrolled.y;
        if (amount != 0 && !filled.isEmpty()) {
            int current = filled.indexOf(BoxSelection.of(slot));
            int next = ScrollWheelHandler.getNextScrollWheelSelection(amount, current, filled.size());
            BoxSelection.set(slot, filled.getInt(next));
        }
        return true;
    }

    @Override
    public void onStopHovering(Slot slot) {
        BoxSelection.clear();
    }

    @Override
    public void onSlotClicked(Slot slot, ContainerInput input) {
    }
}

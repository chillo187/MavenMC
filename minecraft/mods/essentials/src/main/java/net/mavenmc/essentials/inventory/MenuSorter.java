package net.mavenmc.essentials.inventory;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;

/**
 * Sorts a group of menu slots with normal clicks, planned by {@link SortPlanner}. The server runs it in one go; the
 * client (servers without True Essentials) runs a few clicks per tick.
 */
public final class MenuSorter {
    /** Performs a left or right click on a menu slot. */
    @FunctionalInterface
    public interface Clicker {
        void click(int menuSlot, int button);
    }

    private final AbstractContainerMenu menu;
    private final List<Slot> slots;
    private final Clicker clicker;
    private final SortPlanner planner;
    private final List<ItemStack> kinds = new ArrayList<>();
    /** Safety net: a sort needs about two clicks per slot, so this is only reached if clicks have no effect. */
    private int clicksLeft;

    /**
     * @param slots slots to sort, in reading order (from {@link MenuSlots})
     * @param order menu slots in the wanted order of their items; items that are missing here follow at the end
     */
    public MenuSorter(AbstractContainerMenu menu, List<Slot> slots, List<Integer> order, Clicker clicker) {
        this.menu = menu;
        this.slots = List.copyOf(slots);
        this.clicker = clicker;
        this.planner = new SortPlanner(slots.size());
        this.clicksLeft = slots.size() * 6 + 16;
        for (int index : order) {
            if (index >= 0 && index < menu.slots.size()) {
                Slot slot = menu.slots.get(index);
                if (slot.hasItem() && this.slots.contains(slot)) {
                    kindOf(slot.getItem());
                }
            }
        }
        for (int i = 0; i < this.slots.size(); i++) {
            planner.setSlotLimit(i, this.slots.get(i).getMaxStackSize());
        }
    }

    /** Does up to {@code maxClicks} clicks. Returns true when sorting is finished (or can't go on). */
    public boolean run(int maxClicks) {
        for (int i = 0; i < slots.size(); i++) {
            refresh(i);
        }
        refreshCarried();
        planner.invalidate();
        for (int done = 0; done < maxClicks; done++) {
            int next = planner.next();
            if (next < 0 || clicksLeft-- <= 0) {
                return true;
            }
            Slot slot = slots.get(next);
            clicker.click(slot.index, button(menu.getCarried(), slot.getItem()));
            refresh(next);
            refreshCarried();
        }
        return false;
    }

    /** Swapping with a bundle needs the right button: the left one would put the item into the bundle. */
    private static int button(ItemStack carried, ItemStack inSlot) {
        boolean bundleSwap = !carried.isEmpty() && !inSlot.isEmpty()
                && (carried.getItem() instanceof BundleItem || inSlot.getItem() instanceof BundleItem);
        return bundleSwap ? AbstractContainerMenu.CONTAINER_CLICK_SECONDARY : AbstractContainerMenu.CONTAINER_CLICK_PRIMARY;
    }

    private void refresh(int index) {
        ItemStack stack = slots.get(index).getItem();
        planner.setSlot(index, stack.isEmpty() ? 0 : kindOf(stack), stack.getCount());
    }

    private void refreshCarried() {
        ItemStack carried = menu.getCarried();
        planner.setCarried(carried.isEmpty() ? 0 : kindOf(carried), carried.getCount());
    }

    private int kindOf(ItemStack stack) {
        for (int i = 0; i < kinds.size(); i++) {
            if (ItemStack.isSameItemSameComponents(kinds.get(i), stack)) {
                return i;
            }
        }
        kinds.add(stack.copyWithCount(1));
        planner.setKindLimit(kinds.size() - 1, stack.getMaxStackSize());
        return kinds.size() - 1;
    }
}

package net.mavenmc.essentials.inventory;

import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Takes stacks out of a container into the main inventory. The hotbar is only used when the main inventory has no room
 * (owner decision 2026-12-10); a Shift-click would fill the hotbar first. Works with normal clicks like
 * {@link MenuSorter} and is shared by server and client.
 */
public final class TakeOut {
    private static final int LEFT = AbstractContainerMenu.CONTAINER_CLICK_PRIMARY;

    private final AbstractContainerMenu menu;
    private final Player player;
    private final List<Integer> sources;
    private final List<Slot> main;
    private final MenuClicker clicker;
    private int next;
    /** The stack of the current source is on the cursor. */
    private boolean holding;
    /** Safety net against clicks without effect: one per target slot, plus taking and putting back. */
    private int clicksLeft;

    /**
     * @param sources menu slots to empty, from {@link MenuSlots#transferSources}
     * @param main    slots of the main inventory without the hotbar
     */
    public TakeOut(AbstractContainerMenu menu, Player player, List<Integer> sources, List<Slot> main, MenuClicker clicker) {
        this.menu = menu;
        this.player = player;
        this.sources = sources;
        this.main = main;
        this.clicker = clicker;
        this.clicksLeft = sources.size() * (main.size() + 3);
    }

    /** Does up to {@code maxClicks} clicks. Returns true when finished (or when it can't go on). */
    public boolean run(int maxClicks) {
        for (int done = 0; done < maxClicks; done++) {
            if (clicksLeft-- <= 0 || !step()) {
                return true;
            }
        }
        return false;
    }

    /** One click; false when nothing is left to do. */
    private boolean step() {
        ItemStack carried = menu.getCarried();
        if (holding) {
            if (carried.isEmpty()) {
                holding = false;
                next++;
            } else {
                Slot target = MenuSlots.roomFor(main, carried);
                if (target != null) {
                    clicker.click(target.index, LEFT, ContainerInput.PICKUP);
                } else {
                    // Put the rest back; the source is visited again and then goes to the hotbar.
                    clicker.click(sources.get(next), LEFT, ContainerInput.PICKUP);
                    holding = false;
                }
                return true;
            }
        } else if (!carried.isEmpty()) {
            return false; // the player holds something of his own
        }
        while (next < sources.size()) {
            Slot source = menu.slots.get(sources.get(next));
            ItemStack stack = source.getItem();
            if (stack.isEmpty() || !source.mayPickup(player)) {
                next++;
                continue;
            }
            if (source.mayPlace(stack) && MenuSlots.roomFor(main, stack) != null) {
                clicker.click(source.index, LEFT, ContainerInput.PICKUP);
                holding = true;
            } else {
                clicker.click(source.index, LEFT, ContainerInput.QUICK_MOVE);
                next++;
            }
            return true;
        }
        return false;
    }
}

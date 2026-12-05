package net.mavenmc.backpacks;

import net.minecraft.world.Container;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The backpack screen: a vanilla chest menu (so the client uses the vanilla chest screen) whose backpack slots refuse
 * backpacks and whose slot holding the open backpack is locked, so the open backpack can't be moved, dropped or put
 * into itself while its contents are shown.
 */
public final class BackpackMenu extends ChestMenu {
    private final int lockedInventorySlot;
    private final ItemStack backpack;
    private final Predicate<Player> stillThere;

    public BackpackMenu(int containerId, Inventory inventory, Container container, int rows, int lockedInventorySlot,
                        ItemStack backpack, Predicate<Player> stillThere) {
        super(typeFor(rows), containerId, inventory, container, rows);
        this.lockedInventorySlot = lockedInventorySlot;
        this.backpack = backpack;
        this.stillThere = stillThere;
        for (int i = 0; i < slots.size(); i++) {
            Slot old = slots.get(i);
            Slot replacement = null;
            if (old.container == container) {
                replacement = new BackpackSlot(container, old.getContainerSlot(), old.x, old.y);
            } else if (old.container == inventory && old.getContainerSlot() == lockedInventorySlot) {
                replacement = new LockedSlot(inventory, old.getContainerSlot(), old.x, old.y);
            }
            if (replacement != null) {
                replacement.index = old.index;
                slots.set(i, replacement);
            }
        }
    }

    /** The vanilla chest menu type for 2 to 6 rows. */
    public static MenuType<ChestMenu> typeFor(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> throw new IllegalArgumentException("rows " + rows);
        };
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (slotId >= 0 && slotId < slots.size() && slots.get(slotId) instanceof LockedSlot) {
            return;
        }
        if (input == ContainerInput.SWAP && button == lockedInventorySlot) {
            return;
        }
        super.clicked(slotId, button, input, player);
    }

    @Override
    public boolean stillValid(Player player) {
        return !backpack.isEmpty() && stillThere.test(player);
    }

    /** A backpack slot: refuses backpacks. */
    static final class BackpackSlot extends Slot {
        BackpackSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return BackpackRules.mayStore(stack);
        }
    }

    /** The inventory slot that holds the open backpack: nothing goes in or out while the backpack is open. */
    static final class LockedSlot extends Slot {
        LockedSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}

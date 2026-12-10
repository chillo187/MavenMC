package net.mavenmc.backpacks;

import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The quiver's 3 x 3 inventory. It is the vanilla dispenser layout under its own menu type, so the client shows the
 * True Backpacks quiver screen (the dispenser screen plus a back arrow when it was opened from a backpack bay). Only
 * arrows go in, and the quiver itself cannot be moved while it is open from the hand.
 */
public final class QuiverMenu extends DispenserMenu {
    public static final MenuType<QuiverMenu> TYPE = new MenuType<>(QuiverMenu::client, FeatureFlags.VANILLA_SET);
    /** Menu button id: back to the backpack the quiver is installed in. */
    public static final int BACK = 0;

    private final Predicate<Player> stillThere;
    private final Runnable back;
    /** Data slot 0: 1 if opened from a backpack bay (the client then shows the back arrow). */
    private final ContainerData data;

    private QuiverMenu(int id, Inventory inventory, Container container, int lockedSlot, Predicate<Player> stillThere,
                       Runnable back) {
        super(id, inventory, container);
        this.stillThere = stillThere;
        this.back = back;
        this.data = new SimpleContainerData(1);
        data.set(0, back != null ? 1 : 0);
        addDataSlots(data);
        for (int i = 0; i < slots.size(); i++) {
            Slot old = slots.get(i);
            Slot replacement;
            if (old.container == container) {
                replacement = new Slot(container, old.getContainerSlot(), old.x, old.y) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return Quiver.mayHold(stack);
                    }
                };
            } else if (old.container == inventory && old.getContainerSlot() == lockedSlot) {
                replacement = new BackpackMenu.LockedSlot(inventory, old.getContainerSlot(), old.x, old.y);
            } else {
                continue;
            }
            replacement.index = old.index;
            slots.set(i, replacement);
        }
    }

    private static QuiverMenu client(int id, Inventory inventory) {
        return new QuiverMenu(id, inventory, new SimpleContainer(Quiver.SIZE), -1, p -> true, null);
    }

    @Override
    public MenuType<?> getType() {
        return TYPE;
    }

    /**
     * Opens a quiver: {@code save} stores every change somewhere else as well (a quiver installed in a backpack is a
     * copy), {@code lockedSlot} is the inventory slot holding it (-1 if none), {@code stillThere} keeps the menu open,
     * {@code back} reopens the backpack it is installed in (null when opened from the hand).
     */
    public static void open(ServerPlayer player, ItemStack quiver, Consumer<ItemStack> save, int lockedSlot,
                            Predicate<Player> stillThere, Runnable back) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new QuiverMenu(id, inventory,
                new QuiverContainer(quiver, save), lockedSlot, stillThere, back),
                Component.translatable("item.true_backpacks.quiver")));
    }

    /** Whether the back arrow is shown (client and server). */
    public boolean fromBackpack() {
        return data.get(0) == 1;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BACK && back != null) {
            back.run();
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillThere.test(player);
    }

    /** The nine arrow stacks of one quiver item; every change is written straight back into it. */
    static final class QuiverContainer extends SimpleContainer {
        private final ItemStack quiver;
        private final Consumer<ItemStack> save;

        QuiverContainer(ItemStack quiver, Consumer<ItemStack> save) {
            super(Quiver.SIZE);
            this.quiver = quiver;
            this.save = save;
            var items = Quiver.contents(quiver);
            for (int i = 0; i < Quiver.SIZE; i++) {
                getItems().set(i, items.get(i));
            }
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return Quiver.mayHold(stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            Quiver.store(quiver, getItems());
            save.accept(quiver);
        }
    }

    /** For tests: the container behind an open quiver menu. */
    public Container quiverContainer() {
        return slots.get(0).container;
    }
}

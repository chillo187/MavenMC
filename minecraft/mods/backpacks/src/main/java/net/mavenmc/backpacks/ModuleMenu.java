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
 * The 3 x 3 inventory of a quiver or tool belt. It is the vanilla dispenser layout under its own menu types, so the
 * client shows the True Backpacks module screen (the dispenser screen plus a back arrow when it was opened from a
 * backpack bay). Only what the module holds goes in (arrows; tools), and the module cannot be moved while it is open
 * from the hand.
 */
public final class ModuleMenu extends DispenserMenu {
    public static final MenuType<ModuleMenu> QUIVER = new MenuType<>((id, inventory) ->
            client(id, inventory, BackpackModule.QUIVER), FeatureFlags.VANILLA_SET);
    public static final MenuType<ModuleMenu> TOOL_BELT = new MenuType<>((id, inventory) ->
            client(id, inventory, BackpackModule.TOOL_BELT), FeatureFlags.VANILLA_SET);
    /** Menu button id: back to the backpack the module is installed in. */
    public static final int BACK = 0;
    /** Menu button id: the eye button – show or hide the module's displayed items for all players. */
    public static final int TOGGLE_HIDDEN = 1;

    private final BackpackModule module;
    private final Predicate<Player> stillThere;
    private final Runnable back;
    /** Data slot 0: 1 if opened from a backpack bay (back arrow); data slot 1: 1 if the displayed items are hidden. */
    private final ContainerData data;

    private ModuleMenu(int id, Inventory inventory, BackpackModule module, Container container, int lockedSlot,
                       Predicate<Player> stillThere, Runnable back) {
        super(id, inventory, container);
        this.module = module;
        this.stillThere = stillThere;
        this.back = back;
        this.data = new SimpleContainerData(2);
        data.set(0, back != null ? 1 : 0);
        data.set(1, container instanceof ModuleContainer moduleContainer && ModuleItem.hidden(moduleContainer.module) ? 1 : 0);
        addDataSlots(data);
        for (int i = 0; i < slots.size(); i++) {
            Slot old = slots.get(i);
            Slot replacement;
            if (old.container == container) {
                replacement = new Slot(container, old.getContainerSlot(), old.x, old.y) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return holds(module, stack);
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

    private static ModuleMenu client(int id, Inventory inventory, BackpackModule module) {
        return new ModuleMenu(id, inventory, module, new SimpleContainer(ModuleItem.SIZE), -1, p -> true, null);
    }

    /** What a module's inventory takes: arrows for the quiver, tools (single items) for the tool belt. */
    static boolean holds(BackpackModule module, ItemStack stack) {
        return module == BackpackModule.TOOL_BELT ? ToolBelt.mayHold(stack) : Quiver.mayHold(stack);
    }

    @Override
    public MenuType<?> getType() {
        return module == BackpackModule.TOOL_BELT ? TOOL_BELT : QUIVER;
    }

    /**
     * Opens a module: {@code save} stores every change somewhere else as well (a module installed in a backpack is a
     * copy), {@code lockedSlot} is the inventory slot holding it (-1 if none), {@code stillThere} keeps the menu open,
     * {@code back} reopens the backpack it is installed in (null when opened from the hand).
     */
    public static void open(ServerPlayer player, ItemStack stack, Consumer<ItemStack> save, int lockedSlot,
                            Predicate<Player> stillThere, Runnable back) {
        BackpackModule module = ((ModuleItem) stack.getItem()).module();
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ModuleMenu(id, inventory, module,
                new ModuleContainer(stack, save), lockedSlot, stillThere, back), stack.getHoverName()));
    }

    /** Whether the module's displayed items are hidden (eye button; client and server). */
    public boolean displayHidden() {
        return data.get(1) == 1;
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
        if (id == TOGGLE_HIDDEN && slots.get(0).container instanceof ModuleContainer module) {
            boolean hidden = !ModuleItem.hidden(module.module);
            module.module.set(ModuleItem.HIDDEN, hidden);
            module.save.accept(module.module);
            data.set(1, hidden ? 1 : 0);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillThere.test(player);
    }

    /** The nine stacks of one module item; every change is written straight back into it. */
    static final class ModuleContainer extends SimpleContainer {
        private final ItemStack module;
        private final Consumer<ItemStack> save;

        ModuleContainer(ItemStack module, Consumer<ItemStack> save) {
            super(ModuleItem.SIZE);
            this.module = module;
            this.save = save;
            var items = ModuleItem.contents(module);
            for (int i = 0; i < ModuleItem.SIZE; i++) {
                getItems().set(i, items.get(i));
            }
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return ModuleItem.mayHold(module, stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            ModuleItem.store(module, getItems());
            save.accept(module);
        }
    }

    /** For tests: the container behind an open module menu. */
    public Container moduleContainer() {
        return slots.get(0).container;
    }
}

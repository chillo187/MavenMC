package net.mavenmc.backpacks;

import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The backpack screen (rework 2.0): a six-row chest layout with its own menu type and screen. Slots past the unlocked
 * count are locked; the next one is unlocked for experience levels through {@link #clickMenuButton} (the server checks
 * and pays). The backpack slots refuse backpacks and the slot holding the open backpack is locked, so the open
 * backpack can't be moved, dropped or put into itself while it is open.
 */
public final class BackpackMenu extends ChestMenu {
    /** Slot shifts against the six-row chest layout (backpack rows start at y 8, the inventory at y 145). */
    public static final int BACKPACK_SLOT_SHIFT = -10;
    public static final int INVENTORY_SLOT_SHIFT = 6;

    /** Menu button id: unlock the next locked slot. */
    public static final int UNLOCK_NEXT = 0;
    /** Menu button id: sort the unlocked slots. */
    public static final int SORT = 1;

    public static final MenuType<BackpackMenu> TYPE = new MenuType<>(BackpackMenu::client, FeatureFlags.VANILLA_SET);

    /** The backpack behind the menu (item or placed backpack): unlocked slot count and name. */
    public interface Storage {
        int unlocked();

        void setUnlocked(int unlocked);

        /** Sets the custom name, or removes it for {@code null}. */
        void setName(Component name);

        /**
         * The backpack item that carries the unlocked bays and installed modules ({@link BackpackModule}); for a
         * placed backpack its stored item. Changes are made on this stack, then {@link #modulesChanged} is called.
         */
        ItemStack moduleHolder();

        default void modulesChanged() {
        }

        BackpackDesign design();

        /** Changes the look; false where that isn't possible (placed backpacks). */
        boolean setDesign(BackpackDesign design);

        /** Whether {@link #setDesign} can work here. */
        default boolean setDesignPossible() {
            return true;
        }
    }

    /** Menu button id: choose design ({@code SET_DESIGN + ordinal}). */
    public static final int SET_DESIGN = 30;
    /** Data slots: 0 unlocked slots, 1 unlocked bays (bits 0–2), 2 design, 3 design changeable, 4.. progress per design. */
    private static final int DATA_DESIGN = 2;
    private static final int DATA_CUSTOMISABLE = 3;
    private static final int DATA_PROGRESS = 4;

    /**
     * Menu button ids per bay 0..2: unlock it ({@code UNLOCK_BAY + bay}); open the installed module's inventory
     * ({@code OPEN_MODULE + bay}, quiver and tool belt). Modules go in and out of the bays by drag and drop.
     */
    public static final int UNLOCK_BAY = 10;
    public static final int OPEN_MODULE = 40;
    /** Menu button id per bay: switch the installed module on or off ({@code SWITCH_MODULE + bay}; magnet only). */
    public static final int SWITCH_MODULE = 50;

    /** Position of the module slots (inside the bays left of the backpack panel), relative to the screen's left/top. */
    public static final int MODULE_SLOT_X = -35;
    public static final int MODULE_SLOT_Y = 18;
    public static final int MODULE_SLOT_STEP = 24;

    /** Longest backpack name (owner decision 2026-12-09: 20 characters). */
    public static final int MAX_NAME_LENGTH = 20;

    private final int lockedInventorySlot;
    private final Predicate<Player> stillThere;
    /** Opens this backpack again (server side; set by whoever opened it): the module screens' back button. */
    private Runnable reopen;
    /** Client side: the screen hides the module slots while "Customise backpack" covers the bays. */
    public boolean modulesHidden;
    private final Storage storage;
    /** The player who opened the menu (design progress is theirs). */
    private final Player owner;
    /** Unlocked count as seen by this side (synced to the client through a data slot). */
    private final ContainerData data;
    /** Menu index of the first module slot (after the backpack and player inventory slots). */
    private int firstModuleSlot;

    public BackpackMenu(int containerId, Inventory inventory, Container container, Storage storage,
                        int lockedInventorySlot, Predicate<Player> stillThere) {
        super(TYPE, containerId, inventory, container, BackpackSlots.ROWS);
        this.lockedInventorySlot = lockedInventorySlot;
        this.stillThere = stillThere;
        this.storage = storage;
        this.owner = inventory.player;
        this.data = new ContainerData() {
            private final int[] clientValues = new int[DATA_PROGRESS + BackpackDesign.values().length];

            {
                clientValues[0] = BackpackSlots.START;
            }

            @Override
            public int get(int index) {
                if (storage == null) {
                    return clientValues[index];
                }
                return switch (index) {
                    case 0 -> storage.unlocked();
                    case 1 -> BackpackModule.bays(storage.moduleHolder()) | BackpackModule.off(storage.moduleHolder()) << 3;
                    case DATA_DESIGN -> storage.design().ordinal();
                    case DATA_CUSTOMISABLE -> storage.setDesignPossible() ? 1 : 0;
                    default -> owner instanceof ServerPlayer serverPlayer
                            ? DesignUnlocks.progress(serverPlayer, BackpackDesign.values()[index - DATA_PROGRESS]) : 0;
                };
            }

            @Override
            public void set(int index, int value) {
                clientValues[index] = value;
            }

            @Override
            public int getCount() {
                return DATA_PROGRESS + BackpackDesign.values().length;
            }
        };
        addDataSlots(data);
        // Layout of the True Backpacks screen (R5): the backpack panel starts higher (its title sits in a tab above it)
        // and the player inventory panel is separated by a gap, so every slot moves from the chest layout.
        for (int i = 0; i < slots.size(); i++) {
            Slot old = slots.get(i);
            Slot replacement;
            if (old.container == container) {
                replacement = new BackpackSlot(this, container, old.getContainerSlot(), old.x, old.y + BACKPACK_SLOT_SHIFT);
            } else if (old.container == inventory && old.getContainerSlot() == lockedInventorySlot) {
                replacement = new LockedSlot(inventory, old.getContainerSlot(), old.x, old.y + INVENTORY_SLOT_SHIFT);
            } else {
                replacement = new Slot(old.container, old.getContainerSlot(), old.x, old.y + INVENTORY_SLOT_SHIFT);
            }
            replacement.index = old.index;
            slots.set(i, replacement);
        }
        // The installed modules lie in the bays like equipment (owner 2026-12-10) and go in and out by drag and drop.
        firstModuleSlot = slots.size();
        Container modules = storage == null ? new SimpleContainer(3) : new ModuleContainer(storage);
        for (BackpackModule module : BackpackModule.values()) {
            addSlot(new ModuleSlot(this, modules, module, MODULE_SLOT_X, MODULE_SLOT_Y + module.bay() * MODULE_SLOT_STEP));
        }
    }

    /** Client side: contents and unlocks arrive from the server. */
    private static BackpackMenu client(int containerId, Inventory inventory) {
        return new BackpackMenu(containerId, inventory, new SimpleContainer(BackpackSlots.MAX), null, -1, p -> true);
    }

    /** Unlocked slots of the open backpack. */
    public int unlocked() {
        return data.get(0);
    }

    /** Unlocked bays of the open backpack (bits 0–2). */
    public int bays() {
        return data.get(1) & 0b111;
    }

    /** Whether a bay of the open backpack is unlocked (client and server). */
    public boolean bayUnlocked(BackpackModule module) {
        return BackpackModule.unlocked(bays(), module);
    }

    /** Whether a module's on/off button is on (client and server). */
    public boolean moduleSwitchedOn(BackpackModule module) {
        return (data.get(1) >> 3 & (1 << module.bay())) == 0;
    }

    /** Whether a module is installed in the bay (client and server; the module slots are synced like any slot). */
    public boolean moduleInstalled(BackpackModule module) {
        return !moduleSlot(module).getItem().isEmpty();
    }

    /** The slot that shows the module in a bay. */
    public ModuleSlot moduleSlot(BackpackModule module) {
        return (ModuleSlot) slots.get(firstModuleSlot + module.bay());
    }

    /** Current design of the open backpack. */
    public BackpackDesign design() {
        return BackpackDesign.values()[Math.clamp(data.get(DATA_DESIGN), 0, BackpackDesign.values().length - 1)];
    }

    /** Whether the design can be changed here (carried backpacks yes, placed backpacks no). */
    public boolean customisable() {
        return data.get(DATA_CUSTOMISABLE) == 1;
    }

    /** Progress of the player towards a design (0..{@link BackpackDesign#target()}). */
    public int progress(BackpackDesign design) {
        return data.get(DATA_PROGRESS + design.ordinal());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (storage == null) {
            return false;
        }
        if (id == SORT) {
            BackpackSorting.sort(getContainer(), storage.unlocked());
            broadcastChanges();
            return true;
        }
        if (id >= UNLOCK_BAY && id < UNLOCK_BAY + 3) {
            return unlockBay(player, BackpackModule.values()[id - UNLOCK_BAY]);
        }
        if (id >= SWITCH_MODULE && id < SWITCH_MODULE + 3) {
            BackpackModule module = BackpackModule.values()[id - SWITCH_MODULE];
            ItemStack holder = storage.moduleHolder();
            if (!module.hasSwitch() || BackpackModule.installed(holder, module).isEmpty()) {
                return false;
            }
            BackpackModule.switchOff(holder, module, !BackpackModule.switchedOff(holder, module));
            storage.modulesChanged();
            return true;
        }
        if (id >= OPEN_MODULE && id < OPEN_MODULE + 3) {
            return openModule(player, BackpackModule.values()[id - OPEN_MODULE]);
        }
        if (id >= SET_DESIGN && id < SET_DESIGN + BackpackDesign.values().length) {
            BackpackDesign design = BackpackDesign.values()[id - SET_DESIGN];
            if (!(player instanceof ServerPlayer serverPlayer) || !DesignUnlocks.unlocked(serverPlayer, design)
                    || !storage.setDesign(design)) {
                return false;
            }
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                    SoundSource.PLAYERS, 0.8F, 1.0F);
            broadcastChanges();
            return true;
        }
        if (id != UNLOCK_NEXT) {
            return false;
        }
        int unlocked = storage.unlocked();
        int cost = BackpackSlots.costOfNext(unlocked);
        if (cost < 0) {
            return false;
        }
        if (!player.hasInfiniteMaterials()) {
            if (player.experienceLevel < cost) {
                return false;
            }
            player.giveExperienceLevels(-cost);
        }
        storage.setUnlocked(unlocked + 1);
        if (player instanceof ServerPlayer serverPlayer) {
            DesignChallenges.raise(serverPlayer, DesignChallenges.SLOTS, unlocked + 1);
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.6F, 1.2F);
        }
        broadcastChanges();
        return true;
    }

    private boolean unlockBay(Player player, BackpackModule module) {
        ItemStack holder = storage.moduleHolder();
        int bays = BackpackModule.bays(holder);
        if (BackpackModule.unlocked(bays, module)) {
            return false;
        }
        if (!player.hasInfiniteMaterials()) {
            if (player.experienceLevel < BackpackModule.COST) {
                return false;
            }
            player.giveExperienceLevels(-BackpackModule.COST);
        }
        BackpackModule.setBays(holder, BackpackModule.unlock(bays, module));
        storage.modulesChanged();
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.6F, 1.0F);
        }
        broadcastChanges();
        return true;
    }

    /**
     * The open button beside an installed module opens its inventory (spec section 13): the 3 x 3 slots of the
     * quiver or tool belt. Every change
     * is written into the backpack's bay; the backpack slot stays locked while it is open.
     */
    private boolean openModule(Player player, BackpackModule module) {
        if (!module.hasInventory() || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        Storage backpack = storage;
        if (BackpackModule.installed(backpack.moduleHolder(), module).isEmpty()) {
            return false;
        }
        ModuleMenu.open(serverPlayer, BackpackModule.installed(backpack.moduleHolder(), module), changed -> {
            BackpackModule.install(backpack.moduleHolder(), module, changed);
            backpack.modulesChanged();
        }, lockedInventorySlot, stillThere, reopen);
        return true;
    }

    /** What the menu shows (server side; null on the client). */
    public Storage storage() {
        return storage;
    }

    /** Sets how this backpack is opened again (the back button of a module screen). */
    public void setReopen(Runnable reopen) {
        this.reopen = reopen;
    }

    /**
     * Shift-click: a module from a bay goes into the player inventory; a module item from the inventory goes into its
     * free, unlocked bay; everything else moves as in a chest.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot instanceof ModuleSlot) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack copy = stack.copy();
            int inventoryStart = BackpackSlots.ROWS * 9;
            if (!moveItemStackTo(stack, inventoryStart, firstModuleSlot, true)) {
                return ItemStack.EMPTY;
            }
            slot.setByPlayer(ItemStack.EMPTY);
            return copy;
        }
        if (index >= BackpackSlots.ROWS * 9 && index < firstModuleSlot) {
            ItemStack stack = slot.getItem();
            for (BackpackModule module : BackpackModule.values()) {
                ModuleSlot bay = moduleSlot(module);
                if (!stack.isEmpty() && !bay.hasItem() && bay.mayPlace(stack)) {
                    ItemStack copy = stack.copy();
                    bay.setByPlayer(stack.split(1));
                    slot.setChanged();
                    return copy;
                }
            }
        }
        return super.quickMoveStack(player, index);
    }

    /** Renames the backpack (server side, from {@link RenameBackpackPayload}); a blank name removes the custom name. */
    public void rename(String name) {
        if (storage == null) {
            return;
        }
        String clean = StringUtil.filterText(name).strip();
        if (clean.length() > MAX_NAME_LENGTH) {
            clean = clean.substring(0, MAX_NAME_LENGTH);
        }
        storage.setName(clean.isEmpty() ? null : Component.literal(clean));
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
        return stillThere.test(player);
    }

    /** A backpack slot: refuses backpacks; locked until unlocked. */
    public static final class BackpackSlot extends Slot {
        private final BackpackMenu menu;

        BackpackSlot(BackpackMenu menu, Container container, int slot, int x, int y) {
            super(container, slot, x, y);
            this.menu = menu;
        }

        /** Whether this slot is still locked. */
        public boolean locked() {
            return getContainerSlot() >= menu.unlocked();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !locked() && BackpackRules.mayStore(stack);
        }

        /** Locked slots get no white hover highlight, so the green hold-to-unlock fill stays clearly visible. */
        @Override
        public boolean isHighlightable() {
            return !locked();
        }
    }

    /** A bay's module, shown like equipment; vanilla clicks cannot put anything in or take it out. */
    public static final class ModuleSlot extends Slot {
        private final BackpackMenu menu;
        private final BackpackModule module;

        ModuleSlot(BackpackMenu menu, Container container, BackpackModule module, int x, int y) {
            super(container, module.bay(), x, y);
            this.menu = menu;
            this.module = module;
        }

        public BackpackModule module() {
            return module;
        }

        /** Only the bay's own module item, and only into an unlocked bay. */
        @Override
        public boolean mayPlace(ItemStack stack) {
            return module.accepts(stack) && menu.bayUnlocked(module);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean isActive() {
            return !menu.modulesHidden;
        }
    }

    /**
     * Server side: the three module stacks of the backpack. The stacks stay live while the menu is open (a quiver in a
     * bay can be filled like a bundle), and every change is written back into the backpack item.
     */
    private static final class ModuleContainer extends SimpleContainer {
        private final Storage storage;

        ModuleContainer(Storage storage) {
            super(3);
            this.storage = storage;
            for (BackpackModule module : BackpackModule.values()) {
                getItems().set(module.bay(), BackpackModule.installed(storage.moduleHolder(), module));
            }
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            for (BackpackModule module : BackpackModule.values()) {
                BackpackModule.install(storage.moduleHolder(), module, getItems().get(module.bay()));
            }
            storage.modulesChanged();
        }
    }

    /** The inventory slot that holds the open backpack: nothing goes in or out while the backpack is open. */
    public static final class LockedSlot extends Slot {
        public LockedSlot(Container container, int slot, int x, int y) {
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

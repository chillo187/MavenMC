package net.mavenmc.essentials.building;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * The inventory of an armor stand (package B4, owner request 2026-12-12): four armor slots, main hand and off-hand, a
 * button for the next pose, and the player inventory. Opened with a right click on the base plate. The slots work
 * directly on the stand's equipment; the client gets the stand's entity id and current pose through data slots for the
 * live preview and the pose name.
 */
public final class ArmorStandMenu extends AbstractContainerMenu {
    public static final MenuType<ArmorStandMenu> TYPE = new MenuType<>(ArmorStandMenu::new, FeatureFlags.VANILLA_SET);
    /** Menu button id: next pose. */
    public static final int NEXT_POSE = 0;
    /** Stand slots in menu order: helmet, chestplate, leggings, boots, main hand, off-hand. */
    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private static final Identifier[] EMPTY_ICONS = {Identifier.withDefaultNamespace("container/slot/helmet"),
        Identifier.withDefaultNamespace("container/slot/chestplate"), Identifier.withDefaultNamespace("container/slot/leggings"),
        Identifier.withDefaultNamespace("container/slot/boots"), null, Identifier.withDefaultNamespace("container/slot/shield")};
    /** Slot positions (screen layout of {@code ArmorStandScreen}). */
    public static final int ARMOR_X = 8;
    public static final int HAND_X = 152;
    public static final int TOP = 8;
    public static final int INVENTORY_Y = 104;
    private static final int STAND_SLOTS = SLOTS.length;
    private static final int DATA_ENTITY = 0;
    private static final int DATA_POSE = 1;
    /** Distance at which the menu closes (squared blocks), as vanilla containers. */
    private static final double REACH_SQ = 8.0 * 8.0;

    private final ArmorStand stand;
    private final ContainerData data;

    /** Client side: the stand is found through the entity id data slot. */
    private ArmorStandMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null, new SimpleContainer(STAND_SLOTS), new SimpleContainerData(2));
    }

    /** Server side. */
    public ArmorStandMenu(int containerId, Inventory inventory, ArmorStand stand) {
        this(containerId, inventory, stand, new StandContainer(stand), new ContainerData() {
            @Override
            public int get(int index) {
                return index == DATA_ENTITY ? stand.getId() : ArmorStands.current(stand);
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 2;
            }
        });
    }

    private ArmorStandMenu(int containerId, Inventory inventory, ArmorStand stand, Container container, ContainerData data) {
        super(TYPE, containerId);
        this.stand = stand;
        this.data = data;
        for (int i = 0; i < 4; i++) {
            addSlot(new StandSlot(container, i, ARMOR_X, TOP + i * 18));
        }
        addSlot(new StandSlot(container, 4, HAND_X, TOP + 2 * 18));
        addSlot(new StandSlot(container, 5, HAND_X, TOP + 3 * 18));
        addStandardInventorySlots(inventory, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    /** Entity id of the stand (client: for the preview). */
    public int entityId() {
        return this.data.get(DATA_ENTITY);
    }

    /** Index of the current pose in {@link ArmorStands#POSES}, -1 for a pose of its own. */
    public int pose() {
        return this.data.get(DATA_POSE);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != NEXT_POSE || this.stand == null) {
            return false;
        }
        ArmorStands.nextPose(this.stand, player);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.stand == null || this.stand.isAlive() && player.distanceToSqr(this.stand) <= REACH_SQ;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int playerEnd = this.slots.size();
        if (index < STAND_SLOTS) {
            if (!moveItemStackTo(stack, STAND_SLOTS, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int target = targetSlot(stack);
            if (target < 0 || !moveItemStackTo(stack, target, target + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    /** Shift click from the player inventory: armor to its slot, a shield to the off-hand, anything else to the main hand. */
    private int targetSlot(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null) {
            for (int i = 0; i < STAND_SLOTS; i++) {
                if (SLOTS[i] == equippable.slot() && !this.slots.get(i).hasItem()) {
                    return i;
                }
            }
        }
        return this.slots.get(4).hasItem() ? -1 : 4;
    }

    /** A slot of the stand: armor slots take only matching armor (as when worn), hands take anything. */
    private static final class StandSlot extends Slot {
        private final EquipmentSlot equipment;

        StandSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.equipment = SLOTS[index];
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (this.equipment.getType() == EquipmentSlot.Type.HAND) {
                return true;
            }
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            return equippable != null && equippable.slot() == this.equipment;
        }

        @Override
        public int getMaxStackSize() {
            return this.equipment.getType() == EquipmentSlot.Type.HAND ? super.getMaxStackSize() : 1;
        }

        @Override
        public Identifier getNoItemIcon() {
            return EMPTY_ICONS[getContainerSlot()];
        }
    }

    /** The stand's equipment as a container; an item in a hand shows the arms. */
    private record StandContainer(ArmorStand stand) implements Container {
        @Override
        public int getContainerSize() {
            return STAND_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            for (EquipmentSlot slot : SLOTS) {
                if (!this.stand.getItemBySlot(slot).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int index) {
            return this.stand.getItemBySlot(SLOTS[index]);
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            ItemStack current = getItem(index);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = current.split(count);
            this.stand.setItemSlot(SLOTS[index], current.isEmpty() ? ItemStack.EMPTY : current);
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            ItemStack current = getItem(index);
            this.stand.setItemSlot(SLOTS[index], ItemStack.EMPTY);
            return current;
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            this.stand.setItemSlot(SLOTS[index], stack);
            if (!stack.isEmpty() && SLOTS[index].getType() == EquipmentSlot.Type.HAND) {
                this.stand.setShowArms(true);
            }
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return this.stand.isAlive();
        }

        @Override
        public void clearContent() {
            for (EquipmentSlot slot : SLOTS) {
                this.stand.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
    }
}

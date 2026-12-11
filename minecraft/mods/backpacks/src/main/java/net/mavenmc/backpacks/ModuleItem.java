package net.mavenmc.backpacks;

import java.util.Optional;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * A backpack module with its own 3 x 3 inventory in {@link DataComponents#CONTAINER}: the Quiver and the Tool Belt
 * (spec section 13). Right-click opens the inventory, sneak + right-click puts the module on (back or belt slot). In
 * inventories it takes items like a bundle, and its tooltip looks like a bundle's.
 */
public abstract class ModuleItem extends Item {
    public static final int SIZE = 9;

    /**
     * The eye button of the module screen (spec section 13): true hides the module's displayed items (tools on the
     * belt, arrows in the quiver) for all players. Stored on the module item, so every client sees the owner's choice.
     */
    public static final DataComponentType<Boolean> HIDDEN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            TrueBackpacks.id("hidden"), DataComponentType.<Boolean>builder().persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL).build());

    public static boolean hidden(ItemStack module) {
        return module.getOrDefault(HIDDEN, false);
    }

    protected ModuleItem(Properties properties) {
        super(properties);
    }

    /** The backpack bay this module goes into. */
    public abstract BackpackModule module();

    /** What the module holds (arrows; tools). */
    public abstract boolean mayHold(ItemStack stack);

    /** Puts the module in the hand on (back or belt slot); false if that is not possible. */
    protected abstract boolean equip(ServerPlayer player, InteractionHand hand);

    /** Translation key of the line shown in the tooltip while the module is empty. */
    protected abstract String emptyDescription();

    // ---- contents ----------------------------------------------------------------------------------------------

    public static NonNullList<ItemStack> contents(ItemStack module) {
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        module.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void store(ItemStack module, NonNullList<ItemStack> items) {
        module.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    /** Items in the module, counted for the fill bar. */
    public static int count(ItemStack module) {
        int count = 0;
        for (ItemStack stack : contents(module)) {
            count += stack.getCount();
        }
        return count;
    }

    /** The most the module holds: nine full stacks (nine tools for the tool belt). */
    public static int capacity(ItemStack module) {
        return module.getItem() instanceof ToolBeltItem ? SIZE : SIZE * 64;
    }

    public static boolean mayHold(ItemStack module, ItemStack stack) {
        return module.getItem() instanceof ModuleItem item && !stack.isEmpty() && item.mayHold(stack);
    }

    /**
     * Puts as much of {@code stack} into the module as fits, like a bundle: first onto equal stacks, then into free
     * slots. Shrinks {@code stack}; returns how many went in.
     */
    public static int insert(ItemStack module, ItemStack stack) {
        if (!mayHold(module, stack)) {
            return 0;
        }
        NonNullList<ItemStack> items = contents(module);
        int before = stack.getCount();
        for (int i = 0; i < SIZE && !stack.isEmpty(); i++) {
            ItemStack existing = items.get(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)) {
                int move = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(move);
                stack.shrink(move);
            }
        }
        for (int i = 0; i < SIZE && !stack.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, stack.split(stack.getMaxStackSize()));
            }
        }
        int moved = before - stack.getCount();
        if (moved > 0) {
            store(module, items);
        }
        return moved;
    }

    /** Takes the last filled stack out (right-click like a bundle); empty if the module is empty. */
    public static ItemStack removeLast(ItemStack module) {
        NonNullList<ItemStack> items = contents(module);
        for (int i = SIZE - 1; i >= 0; i--) {
            if (!items.get(i).isEmpty()) {
                ItemStack removed = items.get(i);
                items.set(i, ItemStack.EMPTY);
                store(module, items);
                return removed;
            }
        }
        return ItemStack.EMPTY;
    }

    // ---- item behaviour ----------------------------------------------------------------------------------------

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isSecondaryUseActive()) {
                equip(serverPlayer, hand);
            } else {
                ItemStack stack = player.getItemInHand(hand);
                int locked = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
                ModuleMenu.open(serverPlayer, stack, changed -> { }, locked, p -> p.getItemInHand(hand) == stack, null);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * The module on the cursor clicked on a slot, like a bundle: left-click takes the slot's items in; right-click on
     * an empty slot puts the last stack there.
     */
    @Override
    public boolean overrideStackedOnOther(ItemStack module, Slot slot, ClickAction action, Player player) {
        ItemStack other = slot.getItem();
        if (action == ClickAction.PRIMARY && mayHold(other)) {
            int fits = insert(module.copy(), other.copy());
            if (fits > 0) {
                insert(module, slot.safeTake(other.getCount(), fits, player));
                playSound(player, SoundEvents.BUNDLE_INSERT);
            } else {
                playSound(player, SoundEvents.BUNDLE_INSERT_FAIL);
            }
            return true;
        }
        if (action == ClickAction.SECONDARY && other.isEmpty()) {
            ItemStack removed = removeLast(module);
            if (!removed.isEmpty()) {
                ItemStack rest = slot.safeInsert(removed);
                if (!rest.isEmpty()) {
                    insert(module, rest);
                }
                playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
            }
            return true;
        }
        return false;
    }

    /**
     * Items on the cursor clicked on the module in a slot (also one installed in a backpack bay): left-click puts them
     * in; right-click with an empty cursor takes the last stack out.
     */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack module, ItemStack other, Slot slot, ClickAction action, Player player,
                                            SlotAccess access) {
        if (action == ClickAction.PRIMARY && mayHold(other)) {
            if (insert(module, other) > 0) {
                playSound(player, SoundEvents.BUNDLE_INSERT);
                slot.setChanged();
            } else {
                playSound(player, SoundEvents.BUNDLE_INSERT_FAIL);
            }
            return true;
        }
        if (action == ClickAction.SECONDARY && other.isEmpty()) {
            ItemStack removed = removeLast(module);
            if (!removed.isEmpty()) {
                access.set(removed);
                playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
                slot.setChanged();
            }
            return true;
        }
        return false;
    }

    private static void playSound(Player player, SoundEvent sound) {
        player.playSound(sound, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }

    /** Hovering shows the contents like a bundle: a slot grid, or a short description when empty, and a fill bar. */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.of(new ModuleTooltip(stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY),
                count(stack), capacity(stack), emptyDescription()));
    }

    /** Modules never go into shulker boxes, bundles or backpacks (no nesting). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}

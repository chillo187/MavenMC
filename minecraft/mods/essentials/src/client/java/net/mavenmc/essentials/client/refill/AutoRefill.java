package net.mavenmc.essentials.client.refill;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.RefillSettings;
import net.mavenmc.essentials.inventory.MenuSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.item.TridentItem;

/**
 * Refills the hand from the inventory when its last item is used up, breaks or is dropped (package E3). Works with one
 * normal click, so it works on every server.
 *
 * <p>An empty hand alone is no reason: other things empty it as well (swapping hands, sheathing a weapon in True Combat,
 * commands). So the game's own signals for using, breaking and dropping are remembered for a moment, and the inventory
 * is only searched when the hand runs empty after one of them.
 */
public final class AutoRefill {
    /** How long a signal counts; the server may empty the hand a little later. */
    private static final int MEMORY_TICKS = 20;
    /** So long after a refill the old content of the hand may show up again (see {@link Hand#isEcho}). */
    private static final int ECHO_TICKS = 20;
    /** The old content is taken seriously once it stays longer than this; an echo is corrected sooner. */
    private static final int MAX_ECHO_LENGTH = 5;

    /** What is known about one hand. */
    private static final class Hand {
        final InteractionHand hand;
        ItemStack last = ItemStack.EMPTY;
        int broken;
        boolean dropped;
        /** What the last refill replaced (empty, or a bowl, bottle or bucket). */
        ItemStack replaced = ItemStack.EMPTY;
        int echoPossible;
        int echoLength;

        Hand(InteractionHand hand) {
            this.hand = hand;
        }

        void reset() {
            last = ItemStack.EMPTY;
            broken = 0;
            dropped = false;
            echoPossible = 0;
        }

        /**
         * The server reports the used-up item a moment after the client has already refilled. The hand then shows its
         * old content again until the server has handled the refill; that must not count as another used-up item.
         */
        boolean isEcho(ItemStack now) {
            if (echoPossible > 0) {
                echoPossible--;
                boolean old = replaced.isEmpty() ? now.isEmpty() : now.is(replaced.getItem());
                echoLength = old && !ItemStack.matches(last, now) ? echoLength + 1 : 0;
                return echoLength > 0 && echoLength <= MAX_ECHO_LENGTH;
            }
            return false;
        }
    }

    private static final Hand MAIN = new Hand(InteractionHand.MAIN_HAND);
    private static final Hand OFF = new Hand(InteractionHand.OFF_HAND);
    private static LocalPlayer knownPlayer;
    private static int knownSlot;
    /** Ticks left in which an item may be gone because it was used. */
    private static int used;

    private AutoRefill() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoRefill::tick);
        // These events also fire on the server thread in singleplayer.
        UseItemCallback.EVENT.register((player, level, hand) -> used(level.isClientSide()));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> used(level.isClientSide()));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> used(level.isClientSide()));
    }

    private static InteractionResult used(boolean client) {
        if (client) {
            used = MEMORY_TICKS;
        }
        return InteractionResult.PASS;
    }

    /** The server reported that the item in the hand broke; the slot is emptied right after. */
    public static void itemBroke(InteractionHand hand) {
        (hand == InteractionHand.MAIN_HAND ? MAIN : OFF).broken = MEMORY_TICKS;
    }

    /** The drop key was used on the selected slot. */
    public static void itemDropped() {
        MAIN.dropped = true;
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null) {
            knownPlayer = null;
            return;
        }
        int slot = player.getInventory().getSelectedSlot();
        if (player != knownPlayer) {
            OFF.reset();
        }
        if (player != knownPlayer || slot != knownSlot) {
            // Another slot is selected: its content has nothing to do with the last one.
            MAIN.reset();
            knownPlayer = player;
            knownSlot = slot;
        }
        if (player.isUsingItem()) {
            used = MEMORY_TICKS;
        }
        RefillSettings settings = TrueEssentialsClient.CONFIG.get().refill();
        boolean allowed = settings.autoRefill() && canRefill(minecraft, player);
        ItemStack mainBefore = MAIN.last;
        check(minecraft, player, settings, MAIN, OFF.last, allowed);
        check(minecraft, player, settings, OFF, mainBefore, allowed);
        used = Math.max(0, used - 1);
    }

    private static boolean canRefill(Minecraft minecraft, LocalPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasInfiniteMaterials() && minecraft.gameMode != null
                && !(minecraft.gui.screen() instanceof AbstractContainerScreen<?>)
                && player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty();
    }

    private static void check(Minecraft minecraft, LocalPlayer player, RefillSettings settings, Hand hand,
                              ItemStack otherHandBefore, boolean allowed) {
        ItemStack before = hand.last;
        ItemStack now = player.getItemInHand(hand.hand);
        if (hand.isEcho(now)) {
            return;
        }
        if (!ItemStack.matches(before, now)) {
            hand.last = now.copy();
            if (allowed && !before.isEmpty() && isReason(settings, hand, before, now)
                    && !movedToOtherHand(player, hand, before, otherHandBefore)) {
                ItemStack replaced = now.copy();
                if (refill(minecraft, player, settings, hand, before)) {
                    hand.last = player.getItemInHand(hand.hand).copy();
                    hand.replaced = replaced;
                    hand.echoPossible = ECHO_TICKS;
                    hand.echoLength = 0;
                    hand.broken = 0;
                }
            }
        }
        hand.dropped = false;
        hand.broken = Math.max(0, hand.broken - 1);
    }

    /** Whether the change of the hand is one that the player wants refilled. */
    private static boolean isReason(RefillSettings settings, Hand hand, ItemStack before, ItemStack now) {
        boolean gone = now.isEmpty();
        if (hand.dropped) {
            return gone && settings.refillDropped();
        }
        if (gone && hand.broken > 0) {
            return settings.refillTools();
        }
        if (used == 0) {
            return false;
        }
        if (before.isDamageableItem()) {
            // Tools only disappear by breaking (above); tridents also by throwing.
            return gone && before.getItem() instanceof TridentItem && settings.refillTools();
        }
        if (isBucket(before)) {
            return (gone || before.getCount() == 1 && isBucket(now) && !now.is(before.getItem())) && settings.refillBuckets();
        }
        return (gone || before.getCount() == 1 && isVesselChange(before, now)) && settings.refillItems();
    }

    private static boolean isBucket(ItemStack stack) {
        return stack.getItem() instanceof BucketItem || stack.getItem() instanceof SolidBucketItem || stack.is(Items.MILK_BUCKET);
    }

    /** The last stew or potion left its bowl or bottle in the hand, or the last empty one was filled. */
    private static boolean isVesselChange(ItemStack before, ItemStack now) {
        return !now.is(before.getItem()) && (isVessel(before) || isVessel(now));
    }

    private static boolean isVessel(ItemStack stack) {
        return stack.is(Items.BOWL) || stack.is(Items.GLASS_BOTTLE);
    }

    /** The swap key (F) also empties a hand. */
    private static boolean movedToOtherHand(LocalPlayer player, Hand hand, ItemStack before, ItemStack otherBefore) {
        ItemStack other = player.getItemInHand(hand == MAIN ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        return ItemStack.isSameItemSameComponents(other, before) && !ItemStack.isSameItemSameComponents(otherBefore, before);
    }

    private static boolean refill(Minecraft minecraft, LocalPlayer player, RefillSettings settings, Hand hand, ItemStack wanted) {
        Slot source = find(player, settings, wanted);
        int target = hand == MAIN ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        if (source == null) {
            // The worn backpack is asked last; the server moves the stack (True Backpacks).
            return settings.refillFromBackpack() && BackpackRefill.request(player, target, wanted);
        }
        click(minecraft, player, source, target, ContainerInput.SWAP);
        // An empty bowl, bottle or bucket is now in the inventory: put it onto others of its kind.
        ItemStack leftover = source.getItem();
        if (!leftover.isEmpty()) {
            List<Slot> others = new ArrayList<>(MenuSlots.player(player.inventoryMenu, player, false));
            others.remove(source);
            Slot room = MenuSlots.roomFor(others, leftover);
            if (room != null && room.hasItem()) {
                click(minecraft, player, source, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
                click(minecraft, player, room, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.PICKUP);
            }
        }
        return true;
    }

    private static void click(Minecraft minecraft, LocalPlayer player, Slot slot, int button, ContainerInput input) {
        minecraft.gameMode.handleContainerInput(player.inventoryMenu.containerId, slot.index, button, input, player);
    }

    /**
     * The slot to refill from: the same item with the same data. Tools are never exactly alike, so for them the same
     * item counts, preferably with the same enchantments.
     */
    private static Slot find(LocalPlayer player, RefillSettings settings, ItemStack wanted) {
        List<Slot> slots = new ArrayList<>(MenuSlots.player(player.inventoryMenu, player, false));
        if (settings.refillFromHotbar()) {
            int selected = player.getInventory().getSelectedSlot();
            for (Slot slot : MenuSlots.hotbar(player.inventoryMenu, player)) {
                if (slot.getContainerSlot() != selected) {
                    slots.add(slot);
                }
            }
        }
        Slot similar = null;
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (!stack.is(wanted.getItem())) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(stack, wanted)) {
                return slot;
            }
            if (wanted.isDamageableItem()) {
                if (Objects.equals(stack.get(DataComponents.ENCHANTMENTS), wanted.get(DataComponents.ENCHANTMENTS))) {
                    return slot;
                }
                similar = similar == null ? slot : similar;
            }
        }
        return similar;
    }
}

package net.mavenmc.essentials.shulker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Server side of package E5: clicks on or with boxes, and the ender chest contents for players who use it from the
 * inventory. Only players with True Essentials send these payloads, so vanilla clients keep the vanilla clicks.
 */
public final class BoxActions {
    /** How often the ender chest of interested players is checked for changes. */
    private static final int ENDER_CHECK_TICKS = 20;
    /** Players who want the ender chest contents, with the hash of the contents they know. */
    private static final Map<UUID, Integer> ENDER_WATCHERS = new HashMap<>();

    private BoxActions() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(BoxActionPayload.TYPE, BoxActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EnderChestWishPayload.TYPE, EnderChestWishPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EnderChestPayload.TYPE, EnderChestPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BoxActionPayload.TYPE, (payload, context) -> perform(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(EnderChestWishPayload.TYPE, (payload, context) -> {
            if (payload.wanted()) {
                ENDER_WATCHERS.put(context.player().getUUID(), null);
                sendEnderChest(context.player());
            } else {
                ENDER_WATCHERS.remove(context.player().getUUID());
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ENDER_WATCHERS.remove(handler.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(BoxActions::tick);
    }

    static void perform(ServerPlayer player, BoxActionPayload payload) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != payload.containerId() || payload.slot() < 0 || payload.slot() >= menu.slots.size()
                || payload.action() < 0 || payload.action() >= BoxAction.values().length || player.isSpectator()) {
            return;
        }
        Slot slot = menu.getSlot(payload.slot());
        BoxAction action = BoxAction.values()[payload.action()];
        boolean inSlot = action == BoxAction.INSERT_CARRIED || action == BoxAction.EXTRACT_TO_CARRIED;
        ItemStack box = inSlot ? slot.getItem() : menu.getCarried();
        BoxKind kind = BoxKind.of(box);
        if (kind == BoxKind.NONE || (inSlot && !slot.allowModification(player))) {
            return;
        }
        NonNullList<ItemStack> items = BoxContents.read(kind, box, player);
        boolean changed = switch (action) {
            case INSERT_CARRIED -> insertCarried(menu, kind, items, payload.single());
            case EXTRACT_TO_CARRIED -> extractToCarried(menu, items, payload.selected(), payload.single());
            case INSERT_SLOT -> insertSlot(player, slot, kind, items, payload.single());
            case EXTRACT_TO_SLOT -> extractToSlot(slot, items, payload.selected(), payload.single());
        };
        boolean inserted = action == BoxAction.INSERT_CARRIED || action == BoxAction.INSERT_SLOT;
        sound(player, !changed ? SoundEvents.BUNDLE_INSERT_FAIL : inserted ? SoundEvents.BUNDLE_INSERT : SoundEvents.BUNDLE_REMOVE_ONE);
        if (!changed) {
            return;
        }
        BoxContents.write(kind, box, player, items);
        slot.setChanged();
        menu.broadcastChanges();
        if (kind == BoxKind.ENDER_CHEST) {
            sendEnderChest(player);
        }
    }

    private static boolean insertCarried(AbstractContainerMenu menu, BoxKind kind, NonNullList<ItemStack> items, boolean single) {
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty() || !kind.accepts(carried)) {
            return false;
        }
        int moved = BoxContents.insert(items, carried, single ? 1 : carried.getCount());
        carried.shrink(moved);
        return moved > 0;
    }

    private static boolean extractToCarried(AbstractContainerMenu menu, NonNullList<ItemStack> items, int selected, boolean single) {
        int index = BoxContents.pick(items, selected);
        if (index < 0 || !menu.getCarried().isEmpty()) {
            return false;
        }
        ItemStack stack = items.get(index);
        menu.setCarried(stack.split(single ? 1 : stack.getCount()));
        return true;
    }

    private static boolean insertSlot(ServerPlayer player, Slot slot, BoxKind kind, NonNullList<ItemStack> items, boolean single) {
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !kind.accepts(stack) || !slot.mayPickup(player)) {
            return false;
        }
        int amount = Math.min(single ? 1 : stack.getCount(), BoxContents.room(items, stack));
        if (amount <= 0) {
            return false;
        }
        ItemStack taken = slot.safeTake(amount, amount, player);
        int moved = BoxContents.insert(items, taken, taken.getCount());
        taken.shrink(moved);
        if (!taken.isEmpty()) {
            slot.safeInsert(taken);
        }
        return moved > 0;
    }

    private static boolean extractToSlot(Slot slot, NonNullList<ItemStack> items, int selected, boolean single) {
        int index = BoxContents.pick(items, selected);
        if (index < 0) {
            return false;
        }
        ItemStack stack = items.get(index);
        ItemStack inSlot = slot.getItem();
        if (!inSlot.isEmpty() && !ItemStack.isSameItemSameComponents(inSlot, stack)) {
            return false;
        }
        ItemStack moving = stack.copyWithCount(single ? 1 : stack.getCount());
        ItemStack rest = slot.safeInsert(moving);
        int moved = (single ? 1 : stack.getCount()) - rest.getCount();
        stack.shrink(moved);
        return moved > 0;
    }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.8F,
                0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }

    private static void tick(MinecraftServer server) {
        if (ENDER_WATCHERS.isEmpty() || server.getTickCount() % ENDER_CHECK_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ENDER_WATCHERS.containsKey(player.getUUID())) {
                Integer known = ENDER_WATCHERS.get(player.getUUID());
                if (known == null || known != hash(player)) {
                    sendEnderChest(player);
                }
            }
        }
    }

    private static int hash(ServerPlayer player) {
        return ItemStack.hashStackList(player.getEnderChestInventory().getItems());
    }

    private static void sendEnderChest(ServerPlayer player) {
        if (!ENDER_WATCHERS.containsKey(player.getUUID()) || !ServerPlayNetworking.canSend(player, EnderChestPayload.TYPE)) {
            return;
        }
        List<ItemStack> items = BoxContents.read(BoxKind.ENDER_CHEST, ItemStack.EMPTY, player);
        ENDER_WATCHERS.put(player.getUUID(), hash(player));
        ServerPlayNetworking.send(player, new EnderChestPayload(items));
    }
}

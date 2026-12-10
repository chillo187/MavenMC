package net.mavenmc.essentials.client.shulker;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BoxSettings;
import net.mavenmc.essentials.shulker.BoxActionPayload;
import net.mavenmc.essentials.shulker.BoxContents;
import net.mavenmc.essentials.shulker.BoxKind;
import net.mavenmc.essentials.shulker.EnderChestPayload;
import net.mavenmc.essentials.shulker.EnderChestWishPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/** Client side of package E5: which boxes are usable, the ender chest contents from the server. */
public final class BoxClient {
    private static final NonNullList<ItemStack> ENDER_CHEST = NonNullList.withSize(BoxContents.SIZE, ItemStack.EMPTY);
    private static boolean enderChestKnown;
    /** The wish last told the server, or null if not told yet in this connection. */
    private static Boolean toldEnderChest;

    private BoxClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(EnderChestPayload.TYPE, (payload, context) -> {
            for (int slot = 0; slot < BoxContents.SIZE; slot++) {
                ENDER_CHEST.set(slot, slot < payload.items().size() ? payload.items().get(slot) : ItemStack.EMPTY);
            }
            enderChestKnown = true;
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            enderChestKnown = false;
            toldEnderChest = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(BoxClient::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.player == null || !ClientPlayNetworking.canSend(EnderChestWishPayload.TYPE)) {
            return;
        }
        boolean wanted = settings().enderChest();
        if (toldEnderChest == null || toldEnderChest != wanted) {
            toldEnderChest = wanted;
            if (!wanted) {
                enderChestKnown = false;
            }
            ClientPlayNetworking.send(new EnderChestWishPayload(wanted));
        }
    }

    public static BoxSettings settings() {
        return TrueEssentialsClient.CONFIG.get().box();
    }

    /** Whether the server has True Essentials, which moves the items. */
    public static boolean serverSupports() {
        return ClientPlayNetworking.canSend(BoxActionPayload.TYPE);
    }

    /** The kind of box, or {@link BoxKind#NONE} if it is not used here (ender chest switched off). */
    public static BoxKind kind(ItemStack stack) {
        BoxKind kind = BoxKind.of(stack);
        return kind == BoxKind.ENDER_CHEST && !settings().enderChest() ? BoxKind.NONE : kind;
    }

    /** The contents of a usable box, or null if unknown (ender chest not received yet). */
    public static NonNullList<ItemStack> contents(ItemStack box) {
        return switch (kind(box)) {
            case NONE -> null;
            case SHULKER -> BoxContents.ofShulker(box);
            case ENDER_CHEST -> enderChestKnown ? ENDER_CHEST : null;
        };
    }

    /** Whether the wheel over this stack selects box contents (and so does not move items, package E2). */
    public static boolean handlesWheel(ItemStack stack) {
        return settings().boxWheel() && kind(stack) != BoxKind.NONE;
    }
}

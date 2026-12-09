package net.mavenmc.backpacks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.item.Items;

/**
 * The Bamboo design mission (owner decision 2026-12-09): feed 10 different pandas with bamboo. Vanilla keeps no
 * statistic for this, so the fed pandas are stored per player in a persistent attachment (kept through death).
 *
 * <p>A right-click on a panda with bamboo is noted before the interaction ({@link UseEntityCallback}); at the end of
 * the same server tick it counts only if the bamboo in that hand went down – that is exactly when vanilla's
 * {@code Panda.mobInteract} accepted the food (eat, grow up or breed), so a scared panda or one that refused it does
 * not count. Creative players have every design anyway ({@link DesignUnlocks}).
 */
public final class PandaFeeding {
    /** Pandas this player has fed, at most {@link BackpackDesign#BAMBOO}'s target. */
    public static final AttachmentType<List<UUID>> FED = AttachmentRegistry.create(TrueBackpacks.id("fed_pandas"),
            builder -> builder.persistent(UUIDUtil.CODEC.listOf()).copyOnDeath());

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private record Pending(ServerPlayer player, InteractionHand hand, UUID panda, int bambooBefore) {
    }

    private PandaFeeding() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && entity instanceof Panda panda) {
                noteAttempt(serverPlayer, hand, panda);
            }
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> resolveAll());
    }

    /** Notes a right-click on the panda; counted at the end of the tick if the bamboo was taken. */
    public static void noteAttempt(ServerPlayer player, InteractionHand hand, Panda panda) {
        if (player.getItemInHand(hand).is(Items.BAMBOO)) {
            PENDING.put(player.getUUID(), new Pending(player, hand, panda.getUUID(), player.getItemInHand(hand).getCount()));
        }
    }

    /** Counts every noted attempt whose bamboo went down. */
    public static void resolveAll() {
        if (PENDING.isEmpty()) {
            return;
        }
        for (Pending pending : PENDING.values()) {
            var stack = pending.player().getItemInHand(pending.hand());
            int now = stack.is(Items.BAMBOO) ? stack.getCount() : 0;
            if (now < pending.bambooBefore()) {
                record(pending.player(), pending.panda());
            }
        }
        PENDING.clear();
    }

    /** Number of different pandas the player has fed. */
    public static int fed(ServerPlayer player) {
        return player.getAttachedOrElse(FED, List.of()).size();
    }

    private static void record(ServerPlayer player, UUID panda) {
        List<UUID> fed = player.getAttachedOrElse(FED, List.of());
        if (fed.size() >= BackpackDesign.BAMBOO.target() || fed.contains(panda)) {
            return;
        }
        List<UUID> next = new ArrayList<>(fed);
        next.add(panda);
        player.setAttached(FED, List.copyOf(next));
    }
}

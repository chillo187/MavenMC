package net.mavenmc.backpacks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Counters for the design challenges that vanilla keeps no statistic for (designs from Backpacked, owner decision
 * 2026-12-09), stored per player in a persistent attachment that survives death. The others read vanilla statistics
 * ({@link DesignUnlocks}).
 *
 * <p>Interactions are noted when they start (Fabric use events) and counted only if they took effect – the gold
 * ingot was taken by the piglin, the sheep is sheared afterwards – resolved at the end of the same server tick, like
 * {@link PandaFeeding}. Block interactions whose result vanilla guarantees (a full beehive with a glass bottle, a full
 * composter) count at once.
 */
public final class DesignChallenges {
    public static final String HONEY = "honey_bottles";
    public static final String COMPOST = "composter_bone_meal";
    public static final String PIGLIN = "piglin_barters";
    public static final String SHEAR = "sheep_sheared";
    public static final String TREASURE = "buried_treasure";
    public static final String WANDERING = "wandering_trades";
    public static final String SLOTS = "most_slots_unlocked";

    public static final AttachmentType<Map<String, Integer>> COUNTERS = AttachmentRegistry.create(
            TrueBackpacks.id("design_challenges"),
            builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath());

    private static final List<Pending> PENDING = new ArrayList<>();

    private record Pending(ServerPlayer player, String counter, BooleanSupplier tookEffect) {
    }

    private DesignChallenges() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                useBlock(serverPlayer, player.getItemInHand(hand), level.getBlockState(hit.getBlockPos()));
            }
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                if (entity instanceof Piglin piglin) {
                    notePiglin(serverPlayer, hand, piglin);
                } else if (entity instanceof Sheep sheep) {
                    noteShearing(serverPlayer, hand, sheep);
                }
            }
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> resolveAll());
    }

    /** A right-click on a block: honey from a full beehive or bee nest, bone meal from a full composter. */
    public static void useBlock(ServerPlayer player, ItemStack held, BlockState state) {
        if (state.is(BlockTags.BEEHIVES) && state.getValue(BeehiveBlock.HONEY_LEVEL) >= BeehiveBlock.MAX_HONEY_LEVELS
                && held.is(Items.GLASS_BOTTLE)) {
            add(player, HONEY, 1);
        } else if (state.is(Blocks.COMPOSTER) && state.getValue(ComposterBlock.LEVEL) == ComposterBlock.READY) {
            add(player, COMPOST, 1);
        }
    }

    /** Handing a gold ingot to a piglin: counts if the piglin took it (a barter starts). */
    public static void notePiglin(ServerPlayer player, InteractionHand hand, Piglin piglin) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.GOLD_INGOT) && !piglin.isBaby()) {
            int before = held.getCount();
            PENDING.add(new Pending(player, PIGLIN, () -> {
                ItemStack now = player.getItemInHand(hand);
                return (now.is(Items.GOLD_INGOT) ? now.getCount() : 0) < before;
            }));
        }
    }

    /** Shears on a woolly sheep: counts if it is sheared afterwards. */
    public static void noteShearing(ServerPlayer player, InteractionHand hand, Sheep sheep) {
        if (player.getItemInHand(hand).is(Items.SHEARS) && sheep.readyForShearing()) {
            PENDING.add(new Pending(player, SHEAR, sheep::isSheared));
        }
    }

    /** Counts every noted interaction that took effect. */
    public static void resolveAll() {
        if (PENDING.isEmpty()) {
            return;
        }
        for (Pending pending : PENDING) {
            if (pending.tookEffect().getAsBoolean()) {
                add(pending.player(), pending.counter(), 1);
            }
        }
        PENDING.clear();
    }

    public static int get(ServerPlayer player, String counter) {
        return player.getAttachedOrElse(COUNTERS, Map.of()).getOrDefault(counter, 0);
    }

    public static void add(ServerPlayer player, String counter, int amount) {
        Map<String, Integer> next = new HashMap<>(player.getAttachedOrElse(COUNTERS, Map.of()));
        next.merge(counter, amount, (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
        player.setAttached(COUNTERS, Map.copyOf(next));
    }

    /** Keeps the highest value seen (e.g. the most slots ever unlocked on one backpack). */
    public static void raise(ServerPlayer player, String counter, int value) {
        if (value > get(player, counter)) {
            Map<String, Integer> next = new HashMap<>(player.getAttachedOrElse(COUNTERS, Map.of()));
            next.put(counter, value);
            player.setAttached(COUNTERS, Map.copyOf(next));
        }
    }
}

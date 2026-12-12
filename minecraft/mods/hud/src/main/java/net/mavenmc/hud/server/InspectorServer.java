package net.mavenmc.hud.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.hud.network.EntityDataPayload;
import net.mavenmc.hud.network.InspectContentsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.mavenmc.hud.mixin.ArmadilloAccessor;
import net.mavenmc.hud.mixin.ZombieVillagerAccessor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Server part of the Inspector (package I3, like Jade's server side): answers requests for the block (contents)
 * or entity (effects, owner, timers) the player looks at. Checks like Jade: at most one request per 250 ms per player, the block must be loaded
 * and within the player's interaction range. Containers whose loot is not generated yet are not revealed.
 */
public final class InspectorServer {
    /** 5 ticks = 250 ms, Jade's request interval (max. 4 requests per second). */
    public static final int MIN_TICKS_BETWEEN_REQUESTS = 5;

    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private InspectorServer() {
    }

    /** Rate limit shared by block and entity requests: false if the player asked less than 250 ms ago. */
    private static boolean allowed(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = LAST_REQUEST.get(player.getUUID());
        if (last != null && now - last < MIN_TICKS_BETWEEN_REQUESTS && now >= last) {
            return false;
        }
        LAST_REQUEST.put(player.getUUID(), now);
        return true;
    }

    public static void handleBlockRequest(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        if (!allowed(player)) {
            return;
        }
        if (!level.isLoaded(pos) || !player.isWithinBlockInteractionRange(pos, 1.0)) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof Container container)) {
            return;
        }
        List<ItemStack> items = List.of();
        boolean lootNotGenerated = container instanceof RandomizableContainer randomizable && randomizable.getLootTable() != null;
        if (!lootNotGenerated) {
            items = combine(container);
        }
        ServerPlayNetworking.send(player, new InspectContentsPayload(pos.immutable(), items));
    }

    /** Equal items (same item and components) combined, in slot order, at most {@code MAX_ITEMS} entries. */
    public static List<ItemStack> combine(Container container) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack same = null;
            for (ItemStack existing : items) {
                if (ItemStack.isSameItemSameComponents(existing, stack)) {
                    same = existing;
                    break;
                }
            }
            if (same != null) {
                same.grow(stack.getCount());
            } else if (items.size() < InspectContentsPayload.MAX_ITEMS) {
                items.add(stack.copy());
            }
        }
        return items;
    }

    /** Server data of a living entity (I3b): effects, owner, growth / breeding time, next egg. */
    public static void handleEntityRequest(ServerPlayer player, int entityId) {
        if (!allowed(player)) {
            return;
        }
        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof LivingEntity living) || !player.isWithinEntityInteractionRange(entity, 1.0)
                || entity.isInvisibleTo(player)) {
            return;
        }
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance effect : living.getActiveEffects()) {
            if (effects.size() == EntityDataPayload.MAX_EFFECTS) {
                break;
            }
            effects.add(effect);
        }
        String owner = "";
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() != null) {
            owner = ownable.getOwner().getName().getString();
            if (owner.length() > 64) {
                owner = owner.substring(0, 64);
            }
        }
        int age = entity instanceof AgeableMob ageable ? ageable.getAge() : 0;
        int eggTicks = entity instanceof Chicken chicken && !chicken.isBaby() ? Math.max(0, chicken.eggTime) : -1;
        int dropTicks = entity instanceof Armadillo armadillo && !armadillo.isBaby()
                ? Math.max(0, ((ArmadilloAccessor) armadillo).trueHud$scuteTime()) : -1;
        int conversionTicks = entity instanceof ZombieVillager zombie && zombie.isConverting()
                ? Math.max(0, ((ZombieVillagerAccessor) zombie).trueHud$conversionTime()) : -1;
        ServerPlayNetworking.send(player, new EntityDataPayload(entityId, effects, owner, age, eggTicks, dropTicks, conversionTicks));
    }

    public static void forget(ServerPlayer player) {
        LAST_REQUEST.remove(player.getUUID());
    }
}

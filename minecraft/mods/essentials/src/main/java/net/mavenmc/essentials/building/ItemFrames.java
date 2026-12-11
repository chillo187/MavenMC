package net.mavenmc.essentials.building;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.config.BuildSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.StainedGlassPaneBlock;

/**
 * Invisible and locked item frames (package B1), only on the server: vanilla's own invisibility of frames is used, so
 * players without the mod see and use them too. The state is kept in entity tags, which the game saves.
 */
public final class ItemFrames {
    /** A glass pane sits in the frame; it hides the frame while the frame holds an item. */
    public static final String GLASS_TAG = "true_essentials.glass";
    /** The item cannot be turned. */
    public static final String LOCK_TAG = "true_essentials.locked";

    private ItemFrames() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                entity instanceof ItemFrame frame ? use(player, level, hand, frame) : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                entity instanceof ItemFrame frame ? attack(player, level, frame) : InteractionResult.PASS);
        ServerEntityEvents.ENTITY_UNLOAD.register(ItemFrames::unloaded);
    }

    private static BuildSettings settings() {
        return TrueEssentials.CONFIG.get().build();
    }

    static boolean isGlassPane(ItemStack stack) {
        return stack.is(Items.GLASS_PANE) || stack.getItem() instanceof BlockItem block && block.getBlock() instanceof StainedGlassPaneBlock;
    }

    /** Right click on a frame; PASS lets vanilla do its own (put in, turn). */
    public static InteractionResult use(Player player, Level level, InteractionHand hand, ItemFrame frame) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        BuildSettings settings = settings();
        boolean glass = frame.entityTags().contains(GLASS_TAG);
        if (settings.invisibleFrames() && player.isSecondaryUseActive() && isGlassPane(held) && !glass && !frame.getItem().isEmpty()) {
            if (!level.isClientSide()) {
                frame.addTag(GLASS_TAG);
                frame.setInvisible(true);
                held.consume(1, player);
                level.playSound(null, frame.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        boolean locked = frame.entityTags().contains(LOCK_TAG);
        if (settings.lockFrames() && held.is(Items.HONEYCOMB) && !locked && !frame.getItem().isEmpty()) {
            if (!level.isClientSide()) {
                frame.addTag(LOCK_TAG);
                held.consume(1, player);
                level.playSound(null, frame.blockPosition(), SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (settings.lockFrames() && held.is(Items.SHEARS) && locked) {
            if (!level.isClientSide()) {
                frame.removeTag(LOCK_TAG);
                level.playSound(null, frame.blockPosition(), SoundEvents.AXE_WAX_OFF.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        // A locked frame keeps its item turned as it is; the click does nothing.
        if (locked && !frame.getItem().isEmpty() && (held.isEmpty() || !player.isSecondaryUseActive())) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    /** Shift + left click on a hidden frame shows it again and gives the glass pane back; the item stays. */
    public static InteractionResult attack(Player player, Level level, ItemFrame frame) {
        if (!settings().invisibleFrames() || !player.isSecondaryUseActive() || !frame.entityTags().contains(GLASS_TAG)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            frame.removeTag(GLASS_TAG);
            frame.setInvisible(false);
            if (!player.getAbilities().instabuild) {
                ItemStack pane = new ItemStack(Items.GLASS_PANE);
                if (!player.getInventory().add(pane)) {
                    frame.spawnAtLocation((ServerLevel) level, pane);
                }
            }
            level.playSound(null, frame.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        return InteractionResult.SUCCESS;
    }

    /** The item of a frame with a glass pane changed: empty frames show up, so they can be found. */
    public static void itemChanged(ItemFrame frame, ItemStack item) {
        if (!frame.level().isClientSide() && frame.entityTags().contains(GLASS_TAG)) {
            frame.setInvisible(!item.isEmpty());
        }
    }

    /** A frame with a glass pane that was broken drops the pane too. */
    private static void unloaded(Entity entity, ServerLevel level) {
        if (entity instanceof ItemFrame frame && frame.entityTags().contains(GLASS_TAG)
                && entity.getRemovalReason() == Entity.RemovalReason.KILLED) {
            frame.spawnAtLocation(level, new ItemStack(Items.GLASS_PANE));
        }
    }
}

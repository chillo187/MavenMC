package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * The weapon slot on the body (owner decision 2026-12-05): the sheathed main weapon (back or belt) and, for a dual
 * pair, the sheathed off-hand weapon. Saved with the player and synced to everyone who sees them (rendering).
 */
public record SheathedWeapons(ItemStack main, ItemStack off) {
    public static final SheathedWeapons EMPTY = new SheathedWeapons(ItemStack.EMPTY, ItemStack.EMPTY);

    public static final Codec<SheathedWeapons> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("main", ItemStack.EMPTY).forGetter(SheathedWeapons::main),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("off", ItemStack.EMPTY).forGetter(SheathedWeapons::off)
    ).apply(instance, SheathedWeapons::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SheathedWeapons> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, SheathedWeapons::main,
            ItemStack.OPTIONAL_STREAM_CODEC, SheathedWeapons::off,
            SheathedWeapons::new);

    public static final AttachmentType<SheathedWeapons> ATTACHMENT = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "sheathed_weapons"),
            builder -> builder.persistent(CODEC).copyOnDeath().syncWith(STREAM_CODEC, AttachmentSyncPredicate.all()));

    public boolean isEmpty() {
        return main.isEmpty() && off.isEmpty();
    }

    /** Loads the class (registers the attachment) at start. */
    public static void initialize() {
    }
}

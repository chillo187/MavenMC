package net.mavenmc.weapons.hitmarker;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.weapons.TrueWeapons;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

/**
 * Hit markers for ranged weapons (owner request 2026-12-06, modelled on Tfarcenim's HitMarker, CC0): when a player's
 * projectile (arrow, crossbow firework, trident, …) damages or kills a living entity, the server tells that player.
 * The decision is server-side; the client only draws the marker and plays the sound.
 */
public final class HitMarkers {
    public static final SoundEvent SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT, TrueWeapons.id("hitmarker"),
            SoundEvent.createVariableRangeEvent(TrueWeapons.id("hitmarker")));

    private HitMarkers() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(HitMarkerPayload.TYPE, HitMarkerPayload.CODEC);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
            if (!blocked) {
                send(entity, source, false);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> send(entity, source, true));
    }

    private static void send(LivingEntity target, DamageSource source, boolean kill) {
        ServerPlayer player = shooter(target, source);
        if (player != null && ServerPlayNetworking.canSend(player, HitMarkerPayload.TYPE)) {
            ServerPlayNetworking.send(player, new HitMarkerPayload(kill));
        }
    }

    /** The player who gets a hit marker for this damage (the projectile owner, never the target), or {@code null}. */
    public static ServerPlayer shooter(LivingEntity target, DamageSource source) {
        return source.getDirectEntity() instanceof Projectile && source.getEntity() instanceof ServerPlayer player
                && player != target ? player : null;
    }
}

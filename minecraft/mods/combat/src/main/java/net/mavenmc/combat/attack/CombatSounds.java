package net.mavenmc.combat.attack;

import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.weapon.WeaponAttack;
import net.mavenmc.combat.weapon.WeaponType;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Swing sounds of the attacks: one whoosh per hit window, heard by everyone nearby. Weapon types pick one with
 * {@code swing_sound}, single attacks with {@code sound}. Vanilla's hit sounds (strong, weak, critical, knockback) still
 * come from the hit itself.
 */
public final class CombatSounds {
    /** Medium whoosh: swords, longswords, katanas, tachis, tridents, fists (default). */
    public static final Holder<SoundEvent> SWING = register("weapon.swing");
    /** Heavy whoosh: greatswords and other big weapons. */
    public static final Holder<SoundEvent> SWING_HEAVY = register("weapon.swing_heavy");
    /** Light whoosh: daggers. */
    public static final Holder<SoundEvent> SWING_LIGHT = register("weapon.swing_light");
    /** Sharp whoosh: fast blade cuts. */
    public static final Holder<SoundEvent> SWING_SHARP = register("weapon.swing_sharp");
    /** Rod whoosh: spears and polearms. */
    public static final Holder<SoundEvent> SWING_ROD = register("weapon.swing_rod");

    private CombatSounds() {
    }

    private static Holder<SoundEvent> register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, name);
        return Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    /** Loads the class (registers the sounds). Call once from the mod initializer. */
    public static void initialize() {
    }

    /** Plays the swing sound of an attack at the player (all players nearby hear it). */
    public static void swing(ServerPlayer player, WeaponType type, WeaponAttack attack) {
        Identifier id = attack.sound().orElse(type.swingSound());
        // Unknown ids (e.g. a data pack sound) still play if a resource pack defines them.
        Holder<SoundEvent> sound = BuiltInRegistries.SOUND_EVENT.get(id).<Holder<SoundEvent>>map(reference -> reference)
                .orElseGet(() -> Holder.direct(SoundEvent.createVariableRangeEvent(id)));
        float pitch = 0.95F + player.getRandom().nextFloat() * 0.1F;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}

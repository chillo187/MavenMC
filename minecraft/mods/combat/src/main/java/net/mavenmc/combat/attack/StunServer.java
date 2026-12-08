package net.mavenmc.combat.attack;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Hit stun of mobs (server, server thread only): a True Combat hit stops the mob for a moment – no thinking, no
 * walking, no attack ({@code MobMixin} skips its AI step). Players are not stunned yet (PvP later).
 */
public final class StunServer {
    private static final Map<UUID, Entry> STUNS = new HashMap<>();

    private static final class Entry {
        final Mob mob;
        final Stun stun = new Stun();
        long until;

        Entry(Mob mob) {
            this.mob = mob;
        }
    }

    private StunServer() {
    }

    /**
     * A hit landed on a mob: stuns it as long as the impact says.
     *
     * @return the stun time in seconds (0 = none)
     */
    public static float hit(Mob mob, float impact) {
        Entry entry = STUNS.computeIfAbsent(mob.getUUID(), id -> new Entry(mob));
        float seconds = entry.stun.hit(impact, mob.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (seconds > 0.0F) {
            long now = mob.level().getGameTime();
            entry.until = Math.max(entry.until, now + Math.max(1, Math.round(seconds * 20.0F)));
            mob.getNavigation().stop();
            mob.xxa = 0.0F;
            mob.zza = 0.0F;
            mob.setJumping(false);
        }
        return seconds;
    }

    /** Whether the mob is stunned right now (its AI step is skipped). */
    public static boolean isStunned(Mob mob) {
        Entry entry = STUNS.get(mob.getUUID());
        return entry != null && entry.mob == mob && entry.until > mob.level().getGameTime();
    }

    /** Once per server tick: lets the stun reduction wear off and forgets finished stuns. */
    public static void tick(MinecraftServer server) {
        Iterator<Entry> iterator = STUNS.values().iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            entry.stun.tick();
            boolean over = entry.until <= entry.mob.level().getGameTime();
            if (entry.mob.isRemoved() || !entry.mob.isAlive() || (over && entry.stun.idle())) {
                iterator.remove();
            }
        }
    }

    /** Number of mobs with a stun state (game test). */
    public static int tracked() {
        return STUNS.size();
    }
}

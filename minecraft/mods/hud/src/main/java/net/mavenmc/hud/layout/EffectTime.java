package net.mavenmc.hud.layout;

/** Remaining effect time as text. Pure maths, unit-tested. */
public final class EffectTime {
    /** Shown for effects without an end (e.g. from a beacon or a command with "infinite"). */
    public static final String INFINITE = "∞";

    private EffectTime() {
    }

    /** "m:ss" (or "h:mm:ss" from one hour) for the given ticks at 20 ticks per second; {@link #INFINITE} if {@code infinite}. */
    public static String format(int ticks, boolean infinite) {
        if (infinite) {
            return INFINITE;
        }
        int seconds = Math.max(0, ticks) / 20;
        int hours = seconds / 3600;
        int minutes = seconds / 60 % 60;
        int rest = seconds % 60;
        String tail = (rest < 10 ? ":0" : ":") + rest;
        if (hours > 0) {
            return hours + (minutes < 10 ? ":0" : ":") + minutes + tail;
        }
        return minutes + tail;
    }
}

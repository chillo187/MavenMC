package net.mavenmc.healthbar.client;

import java.util.Arrays;

/**
 * Time True HealthBar spends per frame (client game test benchmark, docs/benchmarks): world bars (extract + submit),
 * damage numbers, boss bars and the per-tick work, summed from one boss-bar HUD pass to the next. Off by default; when
 * off, every call is one field read.
 */
public final class FrameTimer {
    private static long[] frames;
    private static int count;
    private static long current;

    private FrameTimer() {
    }

    /** Starts recording up to {@code max} frames. */
    public static void start(int max) {
        frames = new long[max];
        count = -1;
        current = 0;
    }

    /** Stops recording and returns the time per frame in nanoseconds. */
    public static long[] stop() {
        long[] result = frames == null ? new long[0] : Arrays.copyOf(frames, Math.max(0, count));
        frames = null;
        return result;
    }

    static long begin() {
        return frames == null ? 0L : System.nanoTime();
    }

    static void end(long start) {
        if (frames != null) {
            current += System.nanoTime() - start;
        }
    }

    /** Frame boundary (the HUD pass runs once per frame). The first, partial frame is dropped. */
    static void frame() {
        if (frames == null) {
            return;
        }
        if (count >= 0 && count < frames.length) {
            frames[count] = current;
        }
        if (count < frames.length) {
            count++;
        }
        current = 0;
    }
}

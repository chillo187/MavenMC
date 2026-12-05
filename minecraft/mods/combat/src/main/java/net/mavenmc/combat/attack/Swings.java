package net.mavenmc.combat.attack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.weapon.AttackPhase;
import net.minecraft.resources.Identifier;

/**
 * Recorded swings of the attack animations (written by {@code tools/epicfight/ef_to_pal.py} from Epic Fight's
 * animations): per frame the root motion and the transforms of the joints that carry hit boxes. Used on both sides
 * – the server for hit detection, the client for the root motion of its own player.
 *
 * <p>Coordinates are the player's frame: x to the left, y up, z forward, in blocks, feet at the origin.
 */
public final class Swings {
    private static final String RESOURCE = "/" + CombatConfig.MOD_ID + "/swings/epicfight.json";
    private static Map<Identifier, Swing> swings;

    private Swings() {
    }

    /** The swing of an animation, if recorded. */
    public static Optional<Swing> get(Identifier animation) {
        if (swings == null) {
            swings = load();
        }
        return Optional.ofNullable(swings.get(animation));
    }

    private static Map<Identifier, Swing> load() {
        Map<Identifier, Swing> result = new HashMap<>();
        try (InputStream in = Swings.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                TrueCombat.LOGGER.warn("[{}] Swing data {} missing: attacks use the simple hit area.", CombatConfig.MOD_ID, RESOURCE);
                return result;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                result.put(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, entry.getKey()), parse(entry.getValue().getAsJsonObject()));
            }
        } catch (IOException | RuntimeException exception) {
            TrueCombat.LOGGER.error("[{}] Could not read swing data {}", CombatConfig.MOD_ID, RESOURCE, exception);
        }
        return result;
    }

    static Swing parse(JsonObject json) {
        Map<AttackPhase.Joint, float[][]> joints = new EnumMap<>(AttackPhase.Joint.class);
        for (AttackPhase.Joint joint : AttackPhase.Joint.values()) {
            String key = joint.name().toLowerCase(java.util.Locale.ROOT);
            if (json.has(key)) {
                joints.put(joint, frames(json.getAsJsonArray(key)));
            }
        }
        return new Swing(json.get("fps").getAsFloat(), json.get("length").getAsFloat(), frames(json.getAsJsonArray("root")), joints);
    }

    private static float[][] frames(JsonArray array) {
        float[][] frames = new float[array.size()][];
        for (int i = 0; i < frames.length; i++) {
            JsonArray values = array.get(i).getAsJsonArray();
            frames[i] = new float[values.size()];
            for (int j = 0; j < frames[i].length; j++) {
                frames[i][j] = values.get(j).getAsFloat();
            }
        }
        return frames;
    }

    /**
     * One recorded animation.
     *
     * @param root   per frame: root motion since the start (x, y, z)
     * @param joints per frame: rotation (3×3, row-major) and origin (x, y, z) of each joint
     */
    public record Swing(float fps, float length, float[][] root, Map<AttackPhase.Joint, float[][]> joints) {
        /** Root motion at animation time {@code t} (seconds). */
        public double[] rootAt(float t) {
            return sample(root, t);
        }

        /** Rotation and origin of a joint at animation time {@code t}, or {@code null} if not recorded. */
        public double[] jointAt(AttackPhase.Joint joint, float t) {
            float[][] frames = joints.get(joint);
            return frames == null ? null : sample(frames, t);
        }

        private double[] sample(float[][] frames, float t) {
            float position = Math.clamp(t, 0.0F, length) * fps;
            int index = Math.min((int) position, frames.length - 1);
            int next = Math.min(index + 1, frames.length - 1);
            float a = position - index;
            double[] out = new double[frames[index].length];
            for (int i = 0; i < out.length; i++) {
                out[i] = frames[index][i] + (frames[next][i] - frames[index][i]) * a;
            }
            return out;
        }
    }
}

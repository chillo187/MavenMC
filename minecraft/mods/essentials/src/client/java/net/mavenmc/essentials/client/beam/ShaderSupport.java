package net.mavenmc.essentials.client.beam;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamShaderMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Whether loot beams are drawn in the glowing mode for shader packs. Iris is an optional mod: its public API
 * ({@code IrisApi.getInstance().isShaderPackInUse()}) is looked up once by reflection, so True Essentials needs no
 * dependency on it, and asked once per client tick.
 */
public final class ShaderSupport {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_essentials");
    private static final MethodHandle IN_USE = find();
    private static volatile boolean packInUse;

    private ShaderSupport() {
    }

    private static MethodHandle find() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (ClassNotFoundException e) {
            return null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[true_essentials] Iris found, but its API could not be used: {}", e.toString());
            return null;
        }
    }

    /** Asks Iris whether a shader pack is in use (client tick). */
    static void tick() {
        if (IN_USE == null) {
            return;
        }
        try {
            packInUse = (boolean) IN_USE.invoke();
        } catch (Throwable e) {
            packInUse = false;
        }
    }

    /** True: beams, glow and motes are drawn in the glowing mode that shader packs light up. */
    public static boolean glowing() {
        BeamShaderMode mode = TrueEssentialsClient.CONFIG.get().beams().shaderMode();
        return mode == BeamShaderMode.ON || mode == BeamShaderMode.AUTO && packInUse;
    }
}

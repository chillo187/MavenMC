package net.mavenmc.modmenu.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads config screen factories that mods publish through the Mod Menu API (TerraformersMC Mod Menu, MIT
 * license), so True ModMenu can open the settings of third-party mods. See ADR-0010.
 *
 * <p>True ModMenu does not depend on Mod Menu and ships none of its classes: the API is used by reflection,
 * only when its interfaces are present at runtime (normally because Mod Menu is installed). Mods implement
 * {@code ModMenuApi} with:
 * <ul>
 *   <li>{@code getModConfigScreenFactory()} – the screen of the mod itself (the default implementation
 *       provides none, so only overriding classes count),</li>
 *   <li>{@code getProvidedConfigScreenFactories()} – screens for other mod ids; a mod's own factory wins.</li>
 * </ul>
 */
public final class ModMenuApiBridge {
    public static final String ENTRYPOINT = "modmenu";
    public static final String API_CLASS = "com.terraformersmc.modmenu.api.ModMenuApi";
    public static final String FACTORY_CLASS = "com.terraformersmc.modmenu.api.ConfigScreenFactory";
    private static final Logger LOGGER = LoggerFactory.getLogger("true_modmenu/compat");

    /** One {@code modmenu} entrypoint: the providing mod and its API instance. */
    public record Provider(String modId, Object api) {
    }

    private final Class<?> apiType;
    private final Method createMethod;

    /**
     * @param apiType     the {@code ModMenuApi} interface
     * @param factoryType the {@code ConfigScreenFactory} interface (single method {@code create(parent)})
     */
    public ModMenuApiBridge(Class<?> apiType, Class<?> factoryType) {
        this.apiType = apiType;
        this.createMethod = Arrays.stream(factoryType.getMethods())
                .filter(m -> m.getName().equals("create") && m.getParameterCount() == 1)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(factoryType + " has no create(parent) method"));
    }

    /** The bridge for the real Mod Menu API, or empty if its interfaces are not on the classpath. */
    public static Optional<ModMenuApiBridge> forInstalledApi() {
        ClassLoader loader = ModMenuApiBridge.class.getClassLoader();
        try {
            return Optional.of(new ModMenuApiBridge(Class.forName(API_CLASS, false, loader), Class.forName(FACTORY_CLASS, false, loader)));
        } catch (ClassNotFoundException | LinkageError | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Instantiates all {@code modmenu} entrypoints. Broken entrypoints are logged and skipped as a whole. */
    public List<Provider> discover() {
        try {
            return FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, apiType).stream()
                    .map(c -> new Provider(c.getProvider().getMetadata().getId(), (Object) c.getEntrypoint()))
                    .toList();
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Cannot load Mod Menu API entrypoints; third-party settings screens are unavailable.", e);
            return List.of();
        }
    }

    /**
     * Collects the factories of all providers by mod id. A mod's own factory always wins over factories that
     * other mods provide for it; among provided factories the first one wins.
     */
    public Map<String, Object> collect(List<Provider> providers) {
        Map<String, Object> own = new LinkedHashMap<>();
        Map<String, Object> provided = new LinkedHashMap<>();
        for (Provider provider : providers) {
            try {
                if (overrides(provider.api(), "getModConfigScreenFactory")) {
                    Object factory = invoke(provider.api(), "getModConfigScreenFactory");
                    if (factory != null) {
                        own.putIfAbsent(provider.modId(), factory);
                    }
                }
                if (invoke(provider.api(), "getProvidedConfigScreenFactories") instanceof Map<?, ?> map) {
                    map.forEach((id, factory) -> {
                        if (id instanceof String modId && factory != null) {
                            provided.putIfAbsent(modId, factory);
                        }
                    });
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                LOGGER.warn("Mod Menu API entrypoint of {} failed; skipping it.", provider.modId(), e);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>(provided);
        result.putAll(own);
        return result;
    }

    /**
     * Calls {@code factory.create(parent)}.
     *
     * @return the created screen, or empty if the factory returned {@code null} or failed
     */
    public Optional<Object> create(Object factory, Object parent) {
        try {
            return Optional.ofNullable(createMethod.invoke(factory, parent));
        } catch (InvocationTargetException e) {
            LOGGER.error("Config screen factory {} failed.", factory.getClass().getName(), e.getCause());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.error("Cannot call config screen factory {}.", factory.getClass().getName(), e);
        }
        return Optional.empty();
    }

    private boolean overrides(Object api, String method) throws NoSuchMethodException {
        return api.getClass().getMethod(method).getDeclaringClass() != apiType;
    }

    /** Calls through the public interface method, so non-public implementation classes work too. */
    private Object invoke(Object api, String method) throws ReflectiveOperationException {
        return apiType.getMethod(method).invoke(api);
    }
}

package net.mavenmc.core.client.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.mavenmc.core.client.settings.TrueSettingsScreen;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.core.settings.TrueConfigs;

/**
 * Makes the settings of every True mod available in the Mod Menu mod (TerraformersMC): its "Configure" button
 * opens the True settings screen. Registered once, by True Core, through Mod Menu's {@code modmenu} entrypoint;
 * Mod Menu is only a compile-time dependency, so nothing changes for players without it.
 *
 * <p>Mod Menu asks for provided factories lazily (when it looks up a config screen), and some True mods register
 * their settings in their client initializer. The returned map is therefore a live view of {@link TrueConfigs}
 * at the time of each lookup instead of a copy made at startup.
 */
public final class ModMenuSettings implements ModMenuApi {
    @Override
    public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        return new AbstractMap<>() {
            @Override
            public ConfigScreenFactory<?> get(Object modId) {
                return modId instanceof String id ? TrueConfigs.find(id).map(ModMenuSettings::factory).orElse(null) : null;
            }

            @Override
            public boolean containsKey(Object modId) {
                return get(modId) != null;
            }

            @Override
            public java.util.Set<Entry<String, ConfigScreenFactory<?>>> entrySet() {
                List<ManagedConfig<?>> configs = TrueConfigs.all();
                return new AbstractSet<>() {
                    @Override
                    public Iterator<Entry<String, ConfigScreenFactory<?>>> iterator() {
                        return configs.stream()
                                .map(config -> (Entry<String, ConfigScreenFactory<?>>) new SimpleImmutableEntry<String, ConfigScreenFactory<?>>(
                                        config.modId(), factory(config)))
                                .iterator();
                    }

                    @Override
                    public int size() {
                        return configs.size();
                    }
                };
            }
        };
    }

    private static ConfigScreenFactory<?> factory(ManagedConfig<?> config) {
        return parent -> TrueSettingsScreen.create(parent, config);
    }
}

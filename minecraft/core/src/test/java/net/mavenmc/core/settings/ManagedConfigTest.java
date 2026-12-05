package net.mavenmc.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ManagedConfigTest {
    enum Mode { FAST, SAFE }

    record Sample(boolean enabled, int radius, Mode mode, String name) {
        static final Sample DEFAULTS = new Sample(true, 8, Mode.SAFE, "default");
        static final Codec<Sample> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ConfigField.of(Codec.BOOL, "enabled", DEFAULTS.enabled()).forGetter(Sample::enabled),
                ConfigField.of(Codec.intRange(1, 16), "radius", DEFAULTS.radius()).forGetter(Sample::radius),
                ConfigField.of(ConfigField.enumCodec(Mode.class), "mode", DEFAULTS.mode()).forGetter(Sample::mode),
                ConfigField.of(Codec.string(1, 10), "name", DEFAULTS.name()).forGetter(Sample::name)
        ).apply(instance, Sample::new));
        static final ConfigSpec<Sample> SPEC = ConfigSpec.of("sample", CODEC, DEFAULTS);
        static final SettingsSchema<Sample> SETTINGS = SettingsSchema.builder(Sample.class)
                .category("general")
                .toggle("enabled", Sample::enabled, (c, v) -> new Sample(v, c.radius(), c.mode(), c.name()))
                .choice("mode", Mode.class, Sample::mode, (c, v) -> new Sample(c.enabled(), c.radius(), v, c.name()))
                .text("name", 10, Sample::name, (c, v) -> new Sample(c.enabled(), c.radius(), c.mode(), v))
                .category("world")
                .intRange("radius", 1, 16, Sample::radius, (c, v) -> new Sample(c.enabled(), v, c.mode(), c.name()))
                .restartRequired()
                .build();
    }

    @TempDir
    Path dir;

    private ManagedConfig<Sample> load() {
        return ManagedConfig.load("sample_mod", Sample.SPEC, Sample.SETTINGS, dir.resolve("sample.json"));
    }

    @Test
    void saveWritesFileAppliesValueAndNotifiesListeners() throws IOException {
        ManagedConfig<Sample> config = load();
        List<Sample> seen = new ArrayList<>();
        config.addListener(seen::add);
        Sample changed = new Sample(false, 8, Mode.FAST, "hello");

        assertTrue(config.save(changed).isEmpty());

        assertEquals(changed, config.get());
        assertEquals(List.of(changed), seen);
        String file = Files.readString(dir.resolve("sample.json"), StandardCharsets.UTF_8);
        assertTrue(file.contains("\"mode\": \"fast\""), file);
        assertEquals(changed, load().get(), "a fresh load must read the saved values");
    }

    @Test
    void invalidValueIsRejectedAndNothingChanges() {
        ManagedConfig<Sample> config = load();
        Sample invalid = new Sample(true, 8, Mode.SAFE, "far too long name");

        assertTrue(config.save(invalid).isPresent());
        assertEquals(Sample.DEFAULTS, config.get());
    }

    @Test
    void restartIsRequiredOnlyWhileARestartSettingDiffersFromStartup() {
        ManagedConfig<Sample> config = load();
        Setting<Sample> radius = Sample.SETTINGS.settings().stream().filter(s -> s.key().equals("radius")).findFirst().orElseThrow();

        config.save(new Sample(false, 8, Mode.SAFE, "default"));
        assertFalse(config.restartRequired(), "toggle does not need a restart");

        config.save(new Sample(false, 12, Mode.SAFE, "default"));
        assertTrue(config.restartRequired());
        assertTrue(config.restartPending(radius));

        config.save(new Sample(false, 8, Mode.SAFE, "default"));
        assertFalse(config.restartRequired(), "changing back to the startup value needs no restart");
    }

    @Test
    void resetAllRestoresDefaultsAndCategoriesKeepOrder() {
        Sample changed = new Sample(false, 3, Mode.FAST, "x");

        assertEquals(Sample.DEFAULTS, Sample.SETTINGS.resetAll(changed, Sample.DEFAULTS));
        assertEquals(4, Sample.SETTINGS.changed(changed, Sample.DEFAULTS).size());
        assertEquals(List.of("general", "world"), List.copyOf(Sample.SETTINGS.byCategory().keySet()));
    }

    @Test
    void intRangeClampsAndBuilderRejectsDuplicates() {
        Setting.IntRange<Sample> radius = (Setting.IntRange<Sample>) Sample.SETTINGS.byCategory().get("world").getFirst();
        assertEquals(16, radius.with(Sample.DEFAULTS, 99).radius());
        assertTrue(radius.requiresRestart());

        assertThrows(IllegalArgumentException.class, () -> SettingsSchema.builder(Sample.class)
                .toggle("enabled", Sample::enabled, (c, v) -> c)
                .toggle("enabled", Sample::enabled, (c, v) -> c));
    }

    @Test
    void reloadAppliesEditedFileAndKeepsValuesWhenInvalid() throws IOException {
        ManagedConfig<Sample> config = load();
        assertTrue(config.save(Sample.DEFAULTS).isEmpty());
        List<Sample> seen = new ArrayList<>();
        config.addListener(seen::add);
        Path file = dir.resolve("sample.json");

        Files.writeString(file, Files.readString(file, StandardCharsets.UTF_8).replace("\"radius\": 8", "\"radius\": 12"),
                StandardCharsets.UTF_8);
        assertTrue(config.reload().isEmpty());
        assertEquals(12, config.get().radius());
        assertEquals(1, seen.size());

        Files.writeString(file, "{ \"radius\": 99 }", StandardCharsets.UTF_8);
        assertTrue(config.reload().isPresent());
        assertEquals(12, config.get().radius());
        assertEquals(1, seen.size());
    }
}

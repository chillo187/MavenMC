package net.mavenmc.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ActionSettingTest {
    private record Demo(boolean flag) {
    }

    @Test
    void actionRunsAndNeverCountsAsChange() {
        AtomicInteger runs = new AtomicInteger();
        SettingsSchema<Demo> schema = SettingsSchema.builder(Demo.class)
                .category("general")
                .action("open", runs::incrementAndGet)
                .toggle("flag", Demo::flag, (d, v) -> new Demo(v))
                .build();
        Setting.Action<Demo> action = (Setting.Action<Demo>) schema.settings().get(0);

        action.run();

        assertEquals(1, runs.get());
        assertTrue(schema.changed(new Demo(false), new Demo(false)).isEmpty());
        assertEquals(1, schema.changed(new Demo(true), new Demo(false)).size(), "only the toggle differs");
        assertEquals(new Demo(true), schema.resetAll(new Demo(true), new Demo(true)));
    }
}

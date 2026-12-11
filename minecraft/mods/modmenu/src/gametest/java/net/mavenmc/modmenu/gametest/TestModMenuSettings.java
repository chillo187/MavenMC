package net.mavenmc.modmenu.gametest;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Registers a settings screen for the test mod through the Mod Menu API, like most mods do. Its settings must open in
 * True ModMenu with and without the Mod Menu mod installed (ADR-0020).
 */
public final class TestModMenuSettings implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return TestSettingsScreen::new;
    }

    /** A minimal settings screen with a Done button that returns to the previous screen. */
    public static final class TestSettingsScreen extends Screen {
        private final Screen parent;

        TestSettingsScreen(Screen parent) {
            super(Component.literal("Test settings"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                    .bounds(this.width / 2 - 100, this.height / 2, 200, 20).build());
        }

        @Override
        public void onClose() {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}

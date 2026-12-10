package net.mavenmc.hud.gametest;

import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.api.TrueHudPlugin;
import net.mavenmc.hud.layout.Anchor;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Example of the module API (spec E7) as another mod would use it: one text module, hidden at first. Also the
 * reference for {@code docs/guides/TRUE_HUD_MODULES.md}. Registered via the {@code "true_hud"} entrypoint.
 */
public final class ExampleHudPlugin implements TrueHudPlugin {
    public static final String MODULE_ID = "true_hud_gametest:example";
    public static final int EXTRA_ARROW_COUNT = 7;
    public static final String INSPECTOR_LINE = "Example provider line";
    /** Created on first use: item stacks cannot be built while mods are initialised. */
    private static net.minecraft.world.item.ItemStack extraArrows;

    @Override
    public void registerModules(net.mavenmc.hud.api.HudModuleRegistrar registrar) {
        registrar.register(new ExampleModule());
        // Ammo source (API 0.2.0): 7 extra arrows, like arrows in a worn backpack.
        registrar.registerAmmoSource((minecraft, sink) -> {
            if (extraArrows == null) {
                extraArrows = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, EXTRA_ARROW_COUNT);
            }
            sink.accept(extraArrows);
        });
        // Inspector provider (API 0.2.0): one own line for note blocks.
        registrar.registerInspectorProvider(new net.mavenmc.hud.api.InspectorProvider() {
            @Override
            public void appendBlock(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                                    net.minecraft.world.level.block.state.BlockState state, net.mavenmc.hud.api.InspectorLines lines) {
                if (state.is(net.minecraft.world.level.block.Blocks.NOTE_BLOCK)) {
                    lines.add(Component.literal(INSPECTOR_LINE), 0xFF55FFFF);
                }
            }
        });
        // A failing provider must be switched off without crashing the game.
        registrar.registerInspectorProvider(new net.mavenmc.hud.api.InspectorProvider() {
            @Override
            public void appendBlock(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                                    net.minecraft.world.level.block.state.BlockState state, net.mavenmc.hud.api.InspectorLines lines) {
                throw new IllegalStateException("example of a broken provider");
            }
        });
        // Must be rejected (wrong namespace) without crashing.
        registrar.register(new ExampleModule() {
            @Override
            public String id() {
                return "someone_else:example";
            }
        });
    }

    private static class ExampleModule implements HudModule {
        private static final String TEXT = "Dodge ready";

        @Override
        public String id() {
            return MODULE_ID;
        }

        @Override
        public Component name() {
            return Component.literal("Example");
        }

        @Override
        public ModuleLayout defaultLayout() {
            return ModuleLayout.at(false, Anchor.MIDDLE_RIGHT, 4, 0);
        }

        @Override
        public boolean hasContent(Minecraft minecraft) {
            return true;
        }

        @Override
        public int width(Minecraft minecraft) {
            return minecraft.font.width(TEXT);
        }

        @Override
        public int height(Minecraft minecraft) {
            return minecraft.font.lineHeight - 1;
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
            graphics.text(minecraft.font, TEXT, 0, 0, textColor, true);
        }
    }
}

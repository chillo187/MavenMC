package net.mavenmc.combat.client;

import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.api.HudModuleRegistrar;
import net.mavenmc.hud.api.TrueHudPlugin;
import net.mavenmc.hud.layout.Anchor;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Optional True HUD integration (entrypoint {@code true_hud}): the roll cooldown becomes a True HUD module that the
 * player can move, resize and hide in the HUD editor. Fabric only loads this class when True HUD is installed.
 */
public final class DodgeHudPlugin implements TrueHudPlugin {
    public static final String MODULE_ID = "true_combat:dodge";

    @Override
    public void registerModules(HudModuleRegistrar registrar) {
        registrar.register(new DodgeModule());
    }

    private static final class DodgeModule implements HudModule {
        @Override
        public String id() {
            return MODULE_ID;
        }

        @Override
        public Component name() {
            return Component.translatable("true_combat.hud.dodge");
        }

        @Override
        public ModuleLayout defaultLayout() {
            // Centred, with the top of the bars the same distance below the crosshair as without True HUD.
            return ModuleLayout.at(true, Anchor.CENTER, 0, DodgeIndicator.BELOW_CROSSHAIR + DodgeIndicator.BAR_HEIGHT / 2);
        }

        @Override
        public boolean hasContent(Minecraft minecraft) {
            return DodgeIndicator.hasContent(minecraft);
        }

        @Override
        public int width(Minecraft minecraft) {
            return DodgeIndicator.width();
        }

        @Override
        public int height(Minecraft minecraft) {
            return DodgeIndicator.height();
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
            DodgeIndicator.draw(graphics, 0, 0, textColor);
        }
    }
}

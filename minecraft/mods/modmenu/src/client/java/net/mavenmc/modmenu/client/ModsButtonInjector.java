package net.mavenmc.modmenu.client;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.modmenu.client.screen.ModsScreen;
import net.mavenmc.modmenu.layout.ButtonSplit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/**
 * Adds the "Mods" button to the title screen and the pause menu using Fabric's screen events (no mixins).
 *
 * <ul>
 *   <li>Title screen: the Realms button is split in half, "Mods" takes the right half.</li>
 *   <li>Pause menu (26.3 shows feedback/bug report as a row of small icon buttons): a "Mods" icon button is
 *       appended to that row and the row is re-centred.</li>
 * </ul>
 * If no anchor is found (e.g. another mod changed the layout), the title screen falls back to a small button
 * in the top-left corner and the pause menu shows no button.
 *
 * <p>When the Mod Menu mod (TerraformersMC, id {@code modmenu}) is installed too, no buttons are added: it has its
 * own "Mods" buttons, and every True mod's settings open from its list (owner decision 2026-12-11, variant b).
 */
final class ModsButtonInjector {
    private static final List<String> TITLE_ANCHORS = List.of("menu.online");
    private static final List<String> PAUSE_ICON_ANCHORS =
            List.of("menu.reportBugs", "menu.sendFeedback", "menu.playerReporting");
    private static final Identifier MODS_ICON = Identifier.fromNamespaceAndPath("true_modmenu", "icon/mods");
    private static final int ICON_BUTTON_SIZE = 20;
    private static final int ICON_SPRITE_SIZE = 15;

    private ModsButtonInjector() {
    }

    /** Id of the Mod Menu mod (TerraformersMC). */
    static final String MOD_MENU_ID = "modmenu";

    static void register() {
        if (FabricLoader.getInstance().isModLoaded(MOD_MENU_ID)) {
            TrueModMenuClient.LOGGER.info("[{}] Mod Menu is installed: its Mods buttons are used, True ModMenu adds none.", TrueModMenuClient.MOD_ID);
            return;
        }
        ScreenEvents.AFTER_INIT.register((minecraft, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen && TrueModMenuClient.config().titleScreenButton()) {
                addSplitButton(minecraft, screen);
            } else if (screen instanceof PauseScreen && TrueModMenuClient.config().pauseMenuButton()) {
                addIconButton(minecraft, screen);
            }
        });
    }

    private static Button.OnPress openMods(Minecraft minecraft, Screen screen) {
        return button -> minecraft.gui.setScreen(new ModsScreen(screen));
    }

    private static void addSplitButton(Minecraft minecraft, Screen screen) {
        List<AbstractWidget> widgets = Screens.getWidgets(screen);
        Component label = Component.translatable("true_modmenu.button.mods");
        Optional<AbstractWidget> anchor = findByTranslationKey(widgets, TITLE_ANCHORS);
        if (anchor.isPresent() && anchor.get().getWidth() >= 44) {
            AbstractWidget existing = anchor.get();
            ButtonSplit split = ButtonSplit.of(existing.getX(), existing.getWidth());
            existing.setWidth(split.anchorWidth());
            widgets.add(Button.builder(label, openMods(minecraft, screen))
                    .bounds(split.modsX(), existing.getY(), split.modsWidth(), existing.getHeight())
                    .build());
        } else {
            widgets.add(Button.builder(label, openMods(minecraft, screen)).bounds(4, 4, 60, 20).build());
        }
    }

    private static void addIconButton(Minecraft minecraft, Screen screen) {
        List<AbstractWidget> widgets = Screens.getWidgets(screen);
        Optional<AbstractWidget> anchor = findByTranslationKey(widgets, PAUSE_ICON_ANCHORS);
        if (anchor.isEmpty()) {
            TrueModMenuClient.LOGGER.debug("Pause menu icon row not found; no Mods button added.");
            return;
        }
        int rowY = anchor.get().getY();
        List<AbstractWidget> row = widgets.stream()
                .filter(w -> w.getY() == rowY && w.getWidth() == ICON_BUTTON_SIZE && w.getHeight() == ICON_BUTTON_SIZE)
                .sorted(Comparator.comparingInt(AbstractWidget::getX))
                .toList();
        AbstractWidget last = row.getLast();
        int spacing = row.size() > 1 ? row.get(1).getX() - row.get(0).getX() : ICON_BUTTON_SIZE + 4;
        int shift = spacing / 2;
        for (AbstractWidget widget : row) {
            widget.setX(widget.getX() - shift);
        }

        Component label = Component.translatable("true_modmenu.button.mods");
        SpriteIconButton button = SpriteIconButton.builder(label, openMods(minecraft, screen), true)
                .sprite(MODS_ICON, ICON_SPRITE_SIZE, ICON_SPRITE_SIZE)
                .size(ICON_BUTTON_SIZE, ICON_BUTTON_SIZE)
                .build();
        button.setX(last.getX() + spacing);
        button.setY(rowY);
        button.setTooltip(Tooltip.create(label));
        widgets.add(button);
    }

    private static Optional<AbstractWidget> findByTranslationKey(List<AbstractWidget> widgets, List<String> keys) {
        for (String key : keys) {
            for (AbstractWidget widget : widgets) {
                if (widget.getMessage().getContents() instanceof TranslatableContents contents
                        && key.equals(contents.getKey())) {
                    return Optional.of(widget);
                }
            }
        }
        return Optional.empty();
    }
}

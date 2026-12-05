package net.mavenmc.hud.client.modules;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.config.HudConfig.PotionStyle;
import net.mavenmc.hud.layout.EffectTime;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Potion HUD (spec H4): active effects in three styles (owner decision 2026-12-03): icon + time (default),
 * icon + name + time, or framed icon with level + framed time. Effects that end within 10 seconds blink.
 * Texts are built once per tick; {@link #render} only draws.
 */
public final class PotionModule implements HudModule {
    private static final int TIME_COLOR = 0xFFAAAAAA;
    private static final int ENDING_TICKS = 200;
    private static final int BOX_FILL = 0xA0000000;
    private static final int BOX_BORDER = 0xFF8B8B8B;
    private static final int BOX = 22;
    private static final int TIME_BOX_MIN = 40;

    private record Entry(Identifier sprite, String name, String level, String time, boolean ending) {
    }

    private List<Entry> entries = List.of();
    private int nameWidth;
    private int timeWidth;

    @Override
    public String id() {
        return HudConfig.POTION;
    }

    @Override
    public Component name() {
        return Component.translatable("true_hud.module.potion");
    }

    @Override
    public ModuleLayout defaultLayout() {
        return HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.POTION);
    }

    @Override
    public void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.player.getActiveEffects().isEmpty()) {
            entries = List.of();
            return;
        }
        List<Entry> next = new ArrayList<>();
        int names = 0;
        int times = 0;
        for (MobEffectInstance effect : minecraft.player.getActiveEffects()) {
            if (!effect.showIcon()) {
                continue;
            }
            String name = Component.translatable(effect.getDescriptionId()).getString();
            int amplifier = effect.getAmplifier();
            if (amplifier >= 1 && amplifier <= 9) {
                name = name + " " + Component.translatable("enchantment.level." + (amplifier + 1)).getString();
            }
            String time = EffectTime.format(effect.getDuration(), effect.isInfiniteDuration());
            boolean ending = !effect.isInfiniteDuration() && effect.endsWithin(ENDING_TICKS);
            next.add(new Entry(Hud.getMobEffectSprite(effect.getEffect()), name, Integer.toString(amplifier + 1), time, ending));
            names = Math.max(names, minecraft.font.width(name));
            times = Math.max(times, minecraft.font.width(time));
        }
        entries = next;
        nameWidth = names;
        timeWidth = times;
    }

    private static PotionStyle style() {
        return TrueHudClient.config().potionStyle();
    }

    private static int row(PotionStyle style) {
        return style == PotionStyle.BOXED ? BOX + 2 : 18;
    }

    private int timeBox() {
        return Math.max(TIME_BOX_MIN, timeWidth + 8);
    }

    @Override
    public boolean hasContent(Minecraft minecraft) {
        return !entries.isEmpty();
    }

    @Override
    public int width(Minecraft minecraft) {
        return switch (style()) {
            case ICON_TIME -> 20 + timeWidth;
            case ICON_NAME_TIME -> 20 + nameWidth + 6 + timeWidth;
            case BOXED -> BOX + 2 + timeBox();
        };
    }

    @Override
    public int height(Minecraft minecraft) {
        PotionStyle style = style();
        return Math.max(row(style), entries.size() * row(style) - (style == PotionStyle.BOXED ? 2 : 0));
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        PotionStyle style = style();
        int row = row(style);
        boolean blinkOn = ItemListModule.blinkOn();
        List<Entry> current = entries;
        for (int i = 0; i < current.size(); i++) {
            Entry entry = current.get(i);
            int y = i * row;
            float alpha = entry.ending() && !blinkOn ? 0.35f : 1f;
            switch (style) {
                case ICON_TIME -> {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, entry.sprite(), 0, y, 18, 18, alpha);
                    graphics.text(minecraft.font, entry.time(), 20, y + 5, textColor, true);
                }
                case ICON_NAME_TIME -> {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, entry.sprite(), 0, y, 18, 18, alpha);
                    graphics.text(minecraft.font, entry.name(), 20, y + 5, textColor, true);
                    graphics.text(minecraft.font, entry.time(), 26 + nameWidth, y + 5, TIME_COLOR, true);
                }
                case BOXED -> {
                    frame(graphics, 0, y, BOX, BOX);
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, entry.sprite(), 2, y + 2, 18, 18, alpha);
                    graphics.text(minecraft.font, entry.level(), BOX - 1 - minecraft.font.width(entry.level()), y + 1, textColor, true);
                    int boxX = BOX + 2;
                    int boxWidth = timeBox();
                    frame(graphics, boxX, y, boxWidth, BOX);
                    int textX = boxX + (boxWidth - minecraft.font.width(entry.time())) / 2;
                    graphics.text(minecraft.font, entry.time(), textX, y + 7, textColor, true);
                }
            }
        }
    }

    private static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, BOX_BORDER);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, BOX_FILL);
    }
}

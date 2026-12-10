package net.mavenmc.hud.client.modules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Potion HUD (spec H4): active effects in three styles (owner decision 2026-12-03): icon + time (default),
 * icon + name + time, or framed icon with level + framed time; a fourth style (2026-12-10) follows the mod Status
 * Effect Bars: vanilla effect tiles (beneficial row above harmful row) with a bar for the remaining time in the
 * effect's colour. Effects that end within 10 seconds blink.
 * Texts are built once per tick; {@link #render} only draws.
 */
public final class PotionModule implements HudModule {
    private static final int TIME_COLOR = 0xFFAAAAAA;
    private static final int ENDING_TICKS = 200;
    private static final int BOX_FILL = 0xA0000000;
    private static final int BOX_BORDER = 0xFF8B8B8B;
    private static final int BOX = 22;
    private static final int TIME_BOX_MIN = 40;

    // Status Effect Bars style: vanilla tile sprites, 24 px, 1 px gap like the vanilla overlay.
    private static final Identifier TILE = Identifier.fromNamespaceAndPath("minecraft", "hud/effect_background");
    private static final Identifier TILE_AMBIENT = Identifier.fromNamespaceAndPath("minecraft", "hud/effect_background_ambient");
    private static final int TILE_SIZE = 24;
    private static final int TILE_STEP = 25;
    private static final int BAR_TRACK = 0xFF2A2A2A;

    private record Entry(Identifier sprite, String name, String level, String time, boolean ending,
                         boolean beneficial, boolean ambient, int barColor, float fraction) {
    }

    private List<Entry> entries = List.of();
    /**
     * Longest duration seen per effect: the client is not told the starting duration, so – like Status Effect
     * Bars – the bar measures the remaining time against the highest value seen since the effect started.
     */
    private final Map<Holder<MobEffect>, Integer> startDurations = new HashMap<>();
    private int beneficialCount;
    private int harmfulCount;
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
            startDurations.clear();
            beneficialCount = 0;
            harmfulCount = 0;
            return;
        }
        startDurations.keySet().removeIf(effect -> !minecraft.player.hasEffect(effect));
        int good = 0;
        int bad = 0;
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
            boolean beneficial = effect.getEffect().value().isBeneficial();
            float fraction = 0f;
            if (!effect.isInfiniteDuration()) {
                int start = startDurations.merge(effect.getEffect(), effect.getDuration(), Math::max);
                fraction = start <= 0 ? 0f : Math.min(1f, effect.getDuration() / (float) start);
            }
            if (beneficial) {
                good++;
            } else {
                bad++;
            }
            next.add(new Entry(Hud.getMobEffectSprite(effect.getEffect()), name, Integer.toString(amplifier + 1), time, ending,
                    beneficial, effect.isAmbient(), 0xFF000000 | effect.getEffect().value().getColor(),
                    effect.isInfiniteDuration() || effect.isAmbient() ? -1f : fraction));
            names = Math.max(names, minecraft.font.width(name));
            times = Math.max(times, minecraft.font.width(time));
        }
        entries = next;
        beneficialCount = good;
        harmfulCount = bad;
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
            case BARS -> Math.max(1, Math.max(beneficialCount, harmfulCount)) * TILE_STEP - 1;
        };
    }

    @Override
    public int height(Minecraft minecraft) {
        PotionStyle style = style();
        if (style == PotionStyle.BARS) {
            int rows = (beneficialCount > 0 ? 1 : 0) + (harmfulCount > 0 ? 1 : 0);
            return Math.max(1, rows) * TILE_STEP - 1;
        }
        return Math.max(row(style), entries.size() * row(style) - (style == PotionStyle.BOXED ? 2 : 0));
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        PotionStyle style = style();
        int row = row(style);
        boolean blinkOn = ItemListModule.blinkOn();
        List<Entry> current = entries;
        if (style == PotionStyle.BARS) {
            renderBars(graphics, current, blinkOn);
            return;
        }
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
                case BARS -> {
                    // drawn by renderBars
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

    /**
     * Status Effect Bars style: like the vanilla overlay, beneficial effects in the first row and harmful ones in the
     * second, filled from the right edge. Under each icon a 1 px bar in the effect's colour shows the remaining time;
     * effects without an end and beacon (ambient) effects get no bar, as in Status Effect Bars.
     */
    private void renderBars(GuiGraphicsExtractor graphics, List<Entry> current, boolean blinkOn) {
        int width = Math.max(1, Math.max(beneficialCount, harmfulCount)) * TILE_STEP - 1;
        int goodIndex = 0;
        int badIndex = 0;
        for (int i = 0; i < current.size(); i++) {
            Entry entry = current.get(i);
            int index = entry.beneficial() ? goodIndex++ : badIndex++;
            int row = entry.beneficial() || beneficialCount == 0 ? 0 : 1;
            int x = width - TILE_SIZE - index * TILE_STEP;
            int y = row * TILE_STEP;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, entry.ambient() ? TILE_AMBIENT : TILE, x, y, TILE_SIZE, TILE_SIZE);
            float alpha = entry.ending() && !blinkOn ? 0.35f : 1f;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, entry.sprite(), x + 3, y + 3, 18, 18, alpha);
            if (entry.fraction() >= 0f) {
                int barLeft = x + 3;
                int barRight = x + TILE_SIZE - 3;
                int filled = Math.max(entry.fraction() > 0f ? 1 : 0, Math.round((barRight - barLeft) * entry.fraction()));
                graphics.fill(barLeft, y + TILE_SIZE - 3, barRight, y + TILE_SIZE - 2, BAR_TRACK);
                graphics.fill(barLeft, y + TILE_SIZE - 3, barLeft + filled, y + TILE_SIZE - 2, entry.barColor());
            }
        }
    }

    private static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, BOX_BORDER);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, BOX_FILL);
    }
}

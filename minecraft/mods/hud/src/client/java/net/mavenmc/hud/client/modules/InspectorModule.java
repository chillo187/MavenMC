package net.mavenmc.hud.client.modules;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Inspector (spec TRUE_HUD_INSPECTOR_PICKUPS, package I1), modelled on Jade: icon, name and mod of the block,
 * fluid or entity under the crosshair; health and armor for living entities.
 *
 * <p>Deviations from Jade (approved 2026-12-10): the target comes from the game's own {@code hitResult} plus one
 * fluid-only pick per tick instead of an own ray trace (D2), and the lines are rebuilt only when the target or a
 * shown value changes (D3). Nothing is created while drawing.
 */
public final class InspectorModule implements HudModule {
    private enum Kind { NONE, BLOCK, FLUID, ENTITY }

    private static final int MOD_COLOR = 0xFF5555FF;
    private static final int HEALTH_COLOR = 0xFFFF5555;
    private static final int ICON = 16;
    private static final int TEXT_X = 20;
    /** Above this many hearts Jade switches from heart icons to a number; we do the same. */
    private static final int MAX_HEART_ICONS = 20;
    private static final int HEART = 8;

    private static final Identifier HEART_CONTAINER = Identifier.fromNamespaceAndPath("minecraft", "hud/heart/container");
    private static final Identifier HEART_FULL = Identifier.fromNamespaceAndPath("minecraft", "hud/heart/full");
    private static final Identifier HEART_HALF = Identifier.fromNamespaceAndPath("minecraft", "hud/heart/half");
    private static final Identifier ARMOR_FULL = Identifier.fromNamespaceAndPath("minecraft", "hud/armor_full");

    private final Map<String, String> modNames = new HashMap<>();

    private Kind kind = Kind.NONE;
    // Change detection (D3).
    private BlockPos lastPos;
    private BlockState lastState;
    private int lastEntityId = Integer.MIN_VALUE;
    private float lastHealth = -1;
    private float lastMaxHealth = -1;
    private int lastArmor = -1;

    // Shown values.
    private ItemStack icon = ItemStack.EMPTY;
    private String name = "";
    private String modName = "";
    private boolean living;
    private int halfHearts;
    private int maxHalfHearts;
    private String healthText = "";
    private String armorText = "";
    private int width;
    private int height;

    @Override
    public String id() {
        return HudConfig.INSPECTOR;
    }

    @Override
    public Component name() {
        return Component.translatable("true_hud.module.inspector");
    }

    @Override
    public ModuleLayout defaultLayout() {
        return HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.INSPECTOR);
    }

    @Override
    public void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || minecraft.gui.screen() != null) {
            clear();
            return;
        }
        HitResult hit = minecraft.hitResult;
        if (hit instanceof EntityHitResult entityHit) {
            showEntity(minecraft, entityHit.getEntity());
            return;
        }
        // Fluids (Jade default "any"): the game's own target ignores them, so one extra pick per tick.
        HitResult fluidHit = minecraft.player.pick(minecraft.player.blockInteractionRange(), 1f, true);
        if (fluidHit instanceof BlockHitResult fluidBlock && fluidHit.getType() == HitResult.Type.BLOCK) {
            FluidState fluid = minecraft.level.getFluidState(fluidBlock.getBlockPos());
            boolean blockFirst = hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                    && blockHit.getLocation().distanceToSqr(minecraft.player.getEyePosition())
                    <= fluidHit.getLocation().distanceToSqr(minecraft.player.getEyePosition());
            if (!fluid.isEmpty() && !blockFirst) {
                showBlock(minecraft, fluidBlock.getBlockPos(), fluid.createLegacyBlock(), true);
                return;
            }
        }
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            showBlock(minecraft, pos, minecraft.level.getBlockState(pos), false);
            return;
        }
        clear();
    }

    private void clear() {
        kind = Kind.NONE;
        lastPos = null;
        lastState = null;
        lastEntityId = Integer.MIN_VALUE;
    }

    private void showBlock(Minecraft minecraft, BlockPos pos, BlockState state, boolean fluid) {
        Kind newKind = fluid ? Kind.FLUID : Kind.BLOCK;
        if (kind == newKind && state == lastState && pos.equals(lastPos)) {
            return;
        }
        kind = newKind;
        lastPos = pos.immutable();
        lastState = state;
        lastEntityId = Integer.MIN_VALUE;
        living = false;
        if (fluid) {
            FluidState fluidState = state.getFluidState();
            icon = fluidState.getType().isSame(Fluids.WATER) ? new ItemStack(Items.WATER_BUCKET)
                    : fluidState.getType().isSame(Fluids.LAVA) ? new ItemStack(Items.LAVA_BUCKET) : ItemStack.EMPTY;
        } else {
            icon = state.getCloneItemStack(minecraft.level, pos, false);
        }
        name = state.getBlock().getName().getString();
        modName = modName(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
        layout(minecraft);
    }

    private void showEntity(Minecraft minecraft, Entity entity) {
        if (entity.isInvisibleTo(minecraft.player)) {
            clear();
            return;
        }
        float health = entity instanceof LivingEntity alive ? alive.getHealth() : -1;
        float maxHealth = entity instanceof LivingEntity alive ? alive.getMaxHealth() : -1;
        int armor = entity instanceof LivingEntity alive ? alive.getArmorValue() : -1;
        if (kind == Kind.ENTITY && entity.getId() == lastEntityId && health == lastHealth && maxHealth == lastMaxHealth
                && armor == lastArmor) {
            return;
        }
        kind = Kind.ENTITY;
        lastEntityId = entity.getId();
        lastHealth = health;
        lastMaxHealth = maxHealth;
        lastArmor = armor;
        lastPos = null;
        lastState = null;
        if (entity instanceof ItemEntity item) {
            icon = item.getItem();
            name = item.getItem().getHoverName().getString();
        } else {
            icon = ItemStack.EMPTY;
            name = entity.getDisplayName().getString();
        }
        modName = modName(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace());
        living = entity instanceof LivingEntity;
        if (living) {
            maxHalfHearts = (int) Math.ceil(maxHealth);
            halfHearts = (int) Math.ceil(health);
            healthText = maxHalfHearts / 2 > MAX_HEART_ICONS ? format(health) + " / " + format(maxHealth) : "";
            armorText = armor > 0 ? Integer.toString(armor) : "";
        }
        layout(minecraft);
    }

    private static String format(float value) {
        return value == Math.floor(value) ? Integer.toString((int) value) : String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    /** Display name of a mod by its id; cached ("minecraft" → "Minecraft"). */
    private String modName(String namespace) {
        return modNames.computeIfAbsent(namespace, id -> FabricLoader.getInstance().getModContainer(id)
                .map(container -> container.getMetadata().getName())
                .orElse(id));
    }

    private int heartsWidth() {
        int hearts = (maxHalfHearts + 1) / 2;
        return hearts * HEART + 1;
    }

    private void layout(Minecraft minecraft) {
        int textX = icon.isEmpty() ? 0 : TEXT_X;
        int w = textX + Math.max(minecraft.font.width(name), minecraft.font.width(modName));
        int h = Math.max(icon.isEmpty() ? 0 : ICON, 2 * minecraft.font.lineHeight - 1);
        if (living) {
            int healthWidth = healthText.isEmpty() ? heartsWidth() : 10 + minecraft.font.width(healthText);
            int armorWidth = armorText.isEmpty() ? 0 : 6 + 10 + minecraft.font.width(armorText);
            w = Math.max(w, healthWidth + armorWidth);
            h += 11;
        }
        width = w;
        height = h;
    }

    /** Name of the current target, empty if none (for the client game test). */
    public String currentName() {
        return kind == Kind.NONE ? "" : name;
    }

    @Override
    public boolean hasContent(Minecraft minecraft) {
        return kind != Kind.NONE;
    }

    @Override
    public int width(Minecraft minecraft) {
        return width;
    }

    @Override
    public int height(Minecraft minecraft) {
        return height;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        int textX = 0;
        if (!icon.isEmpty()) {
            graphics.item(icon, 0, 0);
            textX = TEXT_X;
        }
        graphics.text(minecraft.font, name, textX, 0, textColor, true);
        graphics.text(minecraft.font, modName, textX, minecraft.font.lineHeight, MOD_COLOR, true);
        if (!living) {
            return;
        }
        int y = Math.max(icon.isEmpty() ? 0 : ICON, 2 * minecraft.font.lineHeight - 1) + 2;
        int x;
        if (healthText.isEmpty()) {
            int hearts = (maxHalfHearts + 1) / 2;
            for (int i = 0; i < hearts; i++) {
                int hx = i * HEART;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, hx, y, 9, 9);
                int filled = halfHearts - i * 2;
                if (filled >= 2) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_FULL, hx, y, 9, 9);
                } else if (filled == 1) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_HALF, hx, y, 9, 9);
                }
            }
            x = heartsWidth();
        } else {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_FULL, 0, y, 9, 9);
            graphics.text(minecraft.font, healthText, 10, y + 1, HEALTH_COLOR, true);
            x = 10 + minecraft.font.width(healthText);
        }
        if (!armorText.isEmpty()) {
            x += 6;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_FULL, x, y, 9, 9);
            graphics.text(minecraft.font, armorText, x + 10, y + 1, textColor, true);
        }
    }
}

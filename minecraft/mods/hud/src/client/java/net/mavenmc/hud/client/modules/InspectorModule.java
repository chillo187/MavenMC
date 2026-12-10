package net.mavenmc.hud.client.modules;

import java.util.HashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.hud.network.EntityDataPayload;
import net.mavenmc.hud.network.InspectBlockPayload;
import net.mavenmc.hud.network.InspectEntityPayload;
import net.mavenmc.hud.network.InspectContentsPayload;
import net.mavenmc.hud.server.InspectorServer;
import java.util.List;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Inspector (spec TRUE_HUD_INSPECTOR_PICKUPS, package I1), modelled on Jade: icon, name and mod of the block,
 * fluid or entity under the crosshair; health and armor for living entities (I1). Details like Jade (I2):
 * breaking progress, harvest tool, growth, redstone, note block, honey, jukebox, lectern, chiseled bookshelf,
 * enchanting power, baby, villager profession and body armor.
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

    // I2 details: up to MAX_LINES extra text lines, harvest tool icon, breaking progress.
    private static final int MAX_LINES = 8;
    private final String[] lines = new String[MAX_LINES];
    private final int[] lineColors = new int[MAX_LINES];
    private int lineCount;
    private ItemStack toolIcon = ItemStack.EMPTY;
    private boolean canHarvest;
    private int destroyStage = -1;
    private int detailTicks;
    /** Lines of other mods' {@link net.mavenmc.hud.api.InspectorProvider}s go into the same detail lines. */
    private final net.mavenmc.hud.api.InspectorLines providerLines = new net.mavenmc.hud.api.InspectorLines() {
        @Override
        public void add(Component text) {
            addLine(text.getString(), GREY);
        }

        @Override
        public void add(Component text, int argb) {
            addLine(text.getString(), argb);
        }
    };

    // I3 server part: container contents (only when the server has True HUD).
    private static final int SLOT = 18;
    private static final int ITEMS_PER_ROW = 9;
    private List<net.minecraft.world.item.ItemStack> contents = List.of();
    private int requestCooldown;
    // I3b server lines for entities (effects, owner, timers).
    private static final int MAX_SERVER_LINES = EntityDataPayload.MAX_EFFECTS + 5;
    private final String[] serverLines = new String[MAX_SERVER_LINES];
    private final int[] serverColors = new int[MAX_SERVER_LINES];
    private int serverLineCount;

    private static final int GREY = 0xFFAAAAAA;
    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF5555;
    private static final String[] NOTES = {"F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F"};
    private static final IntegerProperty[] AGES = {BlockStateProperties.AGE_1, BlockStateProperties.AGE_2,
            BlockStateProperties.AGE_3, BlockStateProperties.AGE_4, BlockStateProperties.AGE_5,
            BlockStateProperties.AGE_7, BlockStateProperties.AGE_15, BlockStateProperties.AGE_25};
    private static final int[] AGE_MAX = {BlockStateProperties.MAX_AGE_1, BlockStateProperties.MAX_AGE_2,
            BlockStateProperties.MAX_AGE_3, BlockStateProperties.MAX_AGE_4, BlockStateProperties.MAX_AGE_5,
            BlockStateProperties.MAX_AGE_7, BlockStateProperties.MAX_AGE_15, BlockStateProperties.MAX_AGE_25};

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
            if (++detailTicks >= 20) {
                detailTicks = 0;
                lastHealth = Float.NaN; // rebuild once per second (other mods' lines may change)
            }
            showEntity(minecraft, entityHit.getEntity());
            requestEntityData(entityHit.getEntity());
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
            // Breaking progress (Jade shows it as a bar): the block the player mines is the one he looks at.
            destroyStage = minecraft.gameMode != null && minecraft.gameMode.isDestroying() ? minecraft.gameMode.getDestroyStage() : -1;
            requestContents(minecraft, pos);
            // Details can change while looking (bookshelves placed, other mods' data): rebuild once per second.
            if (++detailTicks >= 20 && lastState != null) {
                detailTicks = 0;
                blockDetails(minecraft, lastPos, lastState);
                layout(minecraft);
            }
            return;
        }
        clear();
    }

    /**
     * Asks the server for the contents of a block with a block entity, at most every 250 ms (like Jade), so the
     * list stays current while looking. Nothing is sent when the server does not have True HUD.
     */
    private void requestContents(Minecraft minecraft, BlockPos pos) {
        if (--requestCooldown > 0 || kind != Kind.BLOCK || minecraft.level.getBlockEntity(pos) == null
                || !ClientPlayNetworking.canSend(InspectBlockPayload.TYPE)) {
            return;
        }
        requestCooldown = InspectorServer.MIN_TICKS_BETWEEN_REQUESTS;
        ClientPlayNetworking.send(new InspectBlockPayload(pos.immutable()));
    }

    private void requestEntityData(Entity entity) {
        if (--requestCooldown > 0 || kind != Kind.ENTITY || !living
                || !ClientPlayNetworking.canSend(InspectEntityPayload.TYPE)) {
            return;
        }
        requestCooldown = InspectorServer.MIN_TICKS_BETWEEN_REQUESTS;
        ClientPlayNetworking.send(new InspectEntityPayload(entity.getId()));
    }

    /** Entity answer of the server part (game thread): builds the extra lines like Jade. */
    public void acceptEntityData(Minecraft minecraft, EntityDataPayload payload) {
        if (kind != Kind.ENTITY || payload.entityId() != lastEntityId) {
            return;
        }
        serverLineCount = 0;
        if (!payload.owner().isEmpty()) {
            addServerLine(tr("true_hud.inspector.owner", payload.owner()), GREY);
        }
        if (payload.age() < 0) {
            addServerLine(tr("true_hud.inspector.grows_up", time(-payload.age())), GREY);
        } else if (payload.age() > 0) {
            addServerLine(tr("true_hud.inspector.breeding_cooldown", time(payload.age())), GREY);
        }
        if (payload.eggTicks() >= 0) {
            addServerLine(tr("true_hud.inspector.next_egg", time(payload.eggTicks())), GREY);
        }
        if (payload.dropTicks() >= 0) {
            addServerLine(tr("true_hud.inspector.next_scute", time(payload.dropTicks())), GREY);
        }
        if (payload.conversionTicks() >= 0) {
            addServerLine(tr("true_hud.inspector.conversion", time(payload.conversionTicks())), GREEN);
        }
        for (net.minecraft.world.effect.MobEffectInstance effect : payload.effects()) {
            String text = tr(effect.getDescriptionId());
            if (effect.getAmplifier() > 0) {
                text += " " + tr("potion.potency." + effect.getAmplifier());
            }
            text += " " + (effect.isInfiniteDuration() ? "∞" : time(effect.getDuration()));
            addServerLine(text, effect.getEffect().value().isBeneficial() ? GREEN : RED);
        }
        layout(minecraft);
    }

    private void addServerLine(String text, int color) {
        if (serverLineCount < MAX_SERVER_LINES) {
            serverLines[serverLineCount] = text;
            serverColors[serverLineCount] = color;
            serverLineCount++;
        }
    }

    /** Ticks as m:ss (h:mm:ss above an hour). */
    private static String time(int ticks) {
        int seconds = ticks / 20;
        int hours = seconds / 3600;
        int minutes = seconds / 60 % 60;
        int secs = seconds % 60;
        return hours > 0 ? String.format("%d:%02d:%02d", hours, minutes, secs) : String.format("%d:%02d", minutes, secs);
    }

    /** Server lines of the current entity (for the client game test). */
    public String serverLines() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < serverLineCount; i++) {
            text.append(serverLines[i]).append('\n');
        }
        return text.toString();
    }

    /** Answer of the server part (game thread). */
    public void acceptContents(Minecraft minecraft, InspectContentsPayload payload) {
        if (kind != Kind.BLOCK || !payload.pos().equals(lastPos) || payload.items().equals(contents)) {
            return;
        }
        contents = payload.items();
        layout(minecraft);
    }

    /** Number of container entries shown (for the client game test). */
    public int contentCount() {
        return contents.size();
    }

    private void clear() {
        kind = Kind.NONE;
        contents = List.of();
        serverLineCount = 0;
        destroyStage = -1;
        lastPos = null;
        lastState = null;
        lastEntityId = Integer.MIN_VALUE;
    }

    private void showBlock(Minecraft minecraft, BlockPos pos, BlockState state, boolean fluid) {
        Kind newKind = fluid ? Kind.FLUID : Kind.BLOCK;
        if (kind == newKind && state == lastState && pos.equals(lastPos)) {
            return;
        }
        if (!pos.equals(lastPos)) {
            contents = List.of();
            requestCooldown = 0; // ask at once for a new block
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
        if (fluid) {
            lineCount = 0;
            toolIcon = ItemStack.EMPTY;
        } else {
            blockDetails(minecraft, pos, state);
        }
        layout(minecraft);
    }

    private void addLine(String text, int color) {
        if (lineCount < MAX_LINES) {
            lines[lineCount] = text;
            lineColors[lineCount] = color;
            lineCount++;
        }
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** Client-known block details (I2), computed only when the target changes. */
    private void blockDetails(Minecraft minecraft, BlockPos pos, BlockState state) {
        lineCount = 0;
        harvestTool(minecraft, state);
        // Growth (crops, stems, berries, cocoa, nether wart, ...).
        if (state.getBlock() instanceof CropBlock crop) {
            growth(crop.getAge(state), crop.getMaxAge());
        } else {
            for (int i = 0; i < AGES.length; i++) {
                if (state.hasProperty(AGES[i])) {
                    growth(state.getValue(AGES[i]), AGE_MAX[i]);
                    break;
                }
            }
        }
        if (state.hasProperty(BlockStateProperties.POWER)) {
            addLine(tr("true_hud.inspector.power", state.getValue(BlockStateProperties.POWER)), RED);
        }
        if (state.hasProperty(BlockStateProperties.DELAY)) {
            addLine(tr("true_hud.inspector.delay", state.getValue(BlockStateProperties.DELAY)), GREY);
        }
        if (state.hasProperty(BlockStateProperties.MODE_COMPARATOR)) {
            addLine(tr("true_hud.inspector.mode." + state.getValue(BlockStateProperties.MODE_COMPARATOR).getSerializedName()), GREY);
        }
        if (state.hasProperty(BlockStateProperties.NOTE) && state.hasProperty(BlockStateProperties.NOTEBLOCK_INSTRUMENT)) {
            int note = state.getValue(BlockStateProperties.NOTE);
            String instrument = state.getValue(BlockStateProperties.NOTEBLOCK_INSTRUMENT).getSerializedName();
            addLine(tr("true_hud.inspector.note", NOTES[note % NOTES.length], note,
                    tr("true_hud.inspector.instrument." + instrument)), GREY);
        }
        if (state.hasProperty(BlockStateProperties.LEVEL_HONEY)) {
            addLine(tr("true_hud.inspector.honey", state.getValue(BlockStateProperties.LEVEL_HONEY), 5), GREY);
        }
        if (state.hasProperty(BlockStateProperties.HAS_RECORD)) {
            addLine(tr(state.getValue(BlockStateProperties.HAS_RECORD) ? "true_hud.inspector.record" : "true_hud.inspector.no_record"), GREY);
        }
        if (state.hasProperty(BlockStateProperties.HAS_BOOK)) {
            addLine(tr(state.getValue(BlockStateProperties.HAS_BOOK) ? "true_hud.inspector.book" : "true_hud.inspector.no_book"), GREY);
        }
        if (state.getBlock() instanceof ChiseledBookShelfBlock) {
            int books = 0;
            List<BooleanProperty> slots = ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES;
            for (int i = 0; i < slots.size(); i++) {
                if (state.getValue(slots.get(i))) {
                    books++;
                }
            }
            addLine(tr("true_hud.inspector.books", books, slots.size()), GREY);
        }
        if (state.getBlock() instanceof EnchantingTableBlock) {
            int shelves = 0;
            for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
                if (EnchantingTableBlock.isValidBookShelf(minecraft.level, pos, offset)) {
                    shelves++;
                }
            }
            addLine(tr("true_hud.inspector.enchanting_power", shelves), GREY);
        }
        InspectorProviders.appendBlock(minecraft.level, pos, state, providerLines);
    }

    /** Combined amounts can exceed 999; shortened so they fit on the slot (like Jade). */
    private static String shortCount(int count) {
        return count < 1000 ? Integer.toString(count) : (count / 1000) + "k";
    }

    private void growth(int age, int maxAge) {
        if (age >= maxAge) {
            addLine(tr("true_hud.inspector.mature"), GREEN);
        } else {
            addLine(tr("true_hud.inspector.growth", age * 100 / Math.max(1, maxAge)), GREY);
        }
    }

    /**
     * Harvest tool like Jade: the tool type the block needs (by the vanilla "mineable" tags) in the tier it needs
     * ("needs_*_tool" tags), with ✔ when the held item can harvest it.
     */
    private void harvestTool(Minecraft minecraft, BlockState state) {
        String tier = state.is(BlockTags.NEEDS_DIAMOND_TOOL) ? "diamond" : state.is(BlockTags.NEEDS_IRON_TOOL) ? "iron"
                : state.is(BlockTags.NEEDS_STONE_TOOL) ? "stone" : "wooden";
        String type = state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? "pickaxe" : state.is(BlockTags.MINEABLE_WITH_AXE) ? "axe"
                : state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? "shovel" : state.is(BlockTags.MINEABLE_WITH_HOE) ? "hoe" : null;
        if (type == null || state.getDestroySpeed(minecraft.level, lastPos) < 0) {
            toolIcon = ItemStack.EMPTY;
            return;
        }
        toolIcon = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("minecraft", tier + "_" + type)));
        canHarvest = !state.requiresCorrectToolForDrops() || minecraft.player.hasCorrectToolForDrops(state);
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
        if (entity.getId() != lastEntityId) {
            serverLineCount = 0;
            requestCooldown = 0; // ask at once for a new entity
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
        lineCount = 0;
        toolIcon = ItemStack.EMPTY;
        if (entity instanceof AgeableMob ageable && ageable.isBaby()) {
            addLine(tr("true_hud.inspector.baby"), GREY);
        }
        if (entity instanceof Villager villager) {
            String profession = BuiltInRegistries.VILLAGER_PROFESSION.getKey(villager.getVillagerData().profession().value()).getPath();
            if (!"none".equals(profession)) {
                addLine(tr("entity.minecraft.villager." + profession) + " – "
                        + tr("merchant.level." + villager.getVillagerData().level()), GREY);
            }
        }
        if (entity instanceof LivingEntity alive && !alive.getItemBySlot(EquipmentSlot.BODY).isEmpty()) {
            addLine(alive.getItemBySlot(EquipmentSlot.BODY).getHoverName().getString(), GREY);
        }
        InspectorProviders.appendEntity(entity, providerLines);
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
        int w = textX + Math.max(minecraft.font.width(name), minecraft.font.width(modName)) + (toolIcon.isEmpty() ? 0 : 16);
        int h = Math.max(icon.isEmpty() ? 0 : ICON, 2 * minecraft.font.lineHeight - 1);
        for (int i = 0; i < lineCount; i++) {
            w = Math.max(w, minecraft.font.width(lines[i]));
            h += minecraft.font.lineHeight + 1;
        }
        for (int i = 0; i < serverLineCount; i++) {
            w = Math.max(w, minecraft.font.width(serverLines[i]));
            h += minecraft.font.lineHeight + 1;
        }
        if (!contents.isEmpty()) {
            w = Math.max(w, Math.min(contents.size(), ITEMS_PER_ROW) * SLOT);
            h += 1 + ((contents.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW) * SLOT;
        }
        if (living) {
            int healthWidth = healthText.isEmpty() ? heartsWidth() : 10 + minecraft.font.width(healthText);
            int armorWidth = armorText.isEmpty() ? 0 : 6 + 10 + minecraft.font.width(armorText);
            w = Math.max(w, healthWidth + armorWidth);
            h += 11;
        }
        width = w;
        height = h + 3; // room for the breaking-progress bar
    }

    /** Detail lines of the current target (for the client game test). */
    public String detailLines() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lineCount; i++) {
            text.append(lines[i]).append('\n');
        }
        return text.toString();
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
        if (!toolIcon.isEmpty()) {
            // Small tool icon top right with ✔/✘ (like Jade's harvest indicator).
            org.joml.Matrix3x2fStack pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(width - 12, 0);
            pose.scale(0.625f, 0.625f);
            graphics.item(toolIcon, 0, 0);
            pose.popMatrix();
            graphics.text(minecraft.font, canHarvest ? "✔" : "✘", width - 6, 6, canHarvest ? GREEN : RED, true);
        }
        int y = Math.max(icon.isEmpty() ? 0 : ICON, 2 * minecraft.font.lineHeight - 1) + 1;
        for (int i = 0; i < lineCount; i++) {
            graphics.text(minecraft.font, lines[i], 0, y, lineColors[i], true);
            y += minecraft.font.lineHeight + 1;
        }
        for (int i = 0; i < serverLineCount; i++) {
            graphics.text(minecraft.font, serverLines[i], 0, y, serverColors[i], true);
            y += minecraft.font.lineHeight + 1;
        }
        if (!contents.isEmpty()) {
            y += 1;
            for (int i = 0; i < contents.size(); i++) {
                net.minecraft.world.item.ItemStack stack = contents.get(i);
                int x = (i % ITEMS_PER_ROW) * SLOT;
                int itemY = y + (i / ITEMS_PER_ROW) * SLOT;
                graphics.item(stack, x, itemY);
                graphics.itemDecorations(minecraft.font, stack, x, itemY, stack.getCount() > 1 ? shortCount(stack.getCount()) : null);
            }
            y += ((contents.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW) * SLOT;
        }
        if (destroyStage >= 0) {
            int bar = width * (destroyStage + 1) / 10;
            graphics.fill(0, height - 2, width, height - 1, 0x60FFFFFF);
            graphics.fill(0, height - 2, bar, height - 1, 0xFFFFFFFF);
        }
        if (!living) {
            return;
        }
        y += 1;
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

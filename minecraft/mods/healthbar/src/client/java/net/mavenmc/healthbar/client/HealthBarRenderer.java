package net.mavenmc.healthbar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.mavenmc.healthbar.bar.BarLayout;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.bar.Visibility;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Health bars in the world (spec 4.1, YDM-like world mode): a flat bar above the head that faces the camera and
 * gets smaller with distance. Textures are drawn with whole texture pixels and nearest filtering (crisp, "pixel
 * perfect"), full bright and depth-tested, so blocks in front cover them; entities behind walls get no bar at all.
 */
public final class HealthBarRenderer {
    /** Size of one bar pixel in blocks at 100 %. */
    public static final float PIXEL = 0.0125F;
    /** Gap between the name-tag point and the bottom of the bar (blocks). */
    private static final double LIFT = 0.25;
    private static final int FULL_BRIGHT = 0xF000F0;
    /** Distance between two layers of a bar towards the camera, in bar pixels (no z-fighting). */
    private static final float LAYER_STEP = 0.1F;

    private static final Map<BarLayout.Texture, Identifier> TEXTURES = new EnumMap<>(Map.of(
            BarLayout.Texture.BARS, Identifier.fromNamespaceAndPath(HealthBarConfig.MOD_ID, "textures/gui/bars.png"),
            BarLayout.Texture.HEART_CONTAINER, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/heart/container.png"),
            BarLayout.Texture.HEART_FULL, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/heart/full.png"),
            BarLayout.Texture.HEART_HALF, Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/heart/half.png")));
    private static final Map<BarLayout.Texture, RenderType> RENDER_TYPES = new EnumMap<>(BarLayout.Texture.class);

    private static Set<String> blacklist = Set.of();
    private static String blacklistSource;
    private static int barsSubmitted;

    private HealthBarRenderer() {
    }

    public static Identifier texture(BarLayout.Texture texture) {
        return TEXTURES.get(texture);
    }

    /** Bars submitted so far (client game test). */
    public static int barsSubmitted() {
        return barsSubmitted;
    }

    private static Set<String> blacklist(HealthBarConfig config) {
        if (!config.blacklist().equals(blacklistSource)) {
            blacklistSource = config.blacklist();
            blacklist = config.blacklistIds();
        }
        return blacklist;
    }

    /** Which "who" switch the entity falls under. */
    static Visibility.Group group(LivingEntity entity, Player self) {
        if (entity == self) {
            return Visibility.Group.SELF;
        }
        if (entity instanceof Player) {
            return Visibility.Group.PLAYER;
        }
        if (entity instanceof OwnableEntity ownable && self != null && ownable.getOwner() == self) {
            return Visibility.Group.PET;
        }
        return entity instanceof Enemy ? Visibility.Group.HOSTILE : Visibility.Group.PASSIVE;
    }

    /** End of the vanilla extract step: decides whether the bar shows and collects its values. */
    public static void extract(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
        long start = FrameTimer.begin();
        extractBar(entity, state, partialTick);
        FrameTimer.end(start);
    }

    private static void extractBar(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
        BarData data = ((BarDataHolder) state).trueHealthbar$data();
        data.visible = false;
        Minecraft minecraft = Minecraft.getInstance();
        HealthBarConfig config = TrueHealthBarClient.config();
        if (!config.enabled() || minecraft.gui.hud.isHidden() || minecraft.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        EntityTracker.Tracked tracked = EntityTracker.get(entity, now);
        double range = config.range();
        Visibility.Group group = group(entity, minecraft.player);
        if (group == Visibility.Group.SELF && minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        boolean hidden = state.isInvisibleToPlayer || entity.isDeadOrDying() || HideHooks.hidden(entity)
                || MiniBosses.isActive(entity)
                || blacklist(config).contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
        boolean inRange = state.distanceToCameraSq <= range * range;
        if (hidden || !inRange || !Visibility.groupEnabled(config, group)) {
            return;
        }
        Visibility.Facts facts = new Visibility.Facts(group, true,
                group == Visibility.Group.SELF || EntityTracker.lineOfSight(tracked, entity, minecraft),
                EntityTracker.hovered(entity), EntityTracker.recentlyDamaged(tracked, entity, now),
                entity instanceof Mob mob && mob.isAggressive(), false);
        if (!Visibility.shows(config, facts)) {
            return;
        }
        data.visible = true;
        data.type = config.barType();
        data.health = entity.getHealth();
        data.max = entity.getMaxHealth();
        float drain = tracked.drain.update(data.health, now);
        data.drainHealth = config.drain() ? drain : data.health;
        data.text = HealthText.format(data.health, data.max, config.healthText());
        data.name = config.showName() ? entity.getDisplayName().getString() : null;
        Vec3 attachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
        if (attachment == null) {
            data.x = 0.0;
            data.y = state.boundingBoxHeight + 0.5;
            data.z = 0.0;
        } else {
            data.x = attachment.x;
            data.y = attachment.y;
            data.z = attachment.z;
        }
        if (config.showName()) {
            state.nameTag = null; // the bar shows the name instead of the vanilla name tag (like the reference)
        }
    }

    /** End of the vanilla submit step: draws the bar (pose is at the entity position). */
    public static void submit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                              CameraRenderState camera) {
        long start = FrameTimer.begin();
        submitBar(state, poseStack, collector, camera);
        FrameTimer.end(start);
    }

    private static void submitBar(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                  CameraRenderState camera) {
        BarData data = ((BarDataHolder) state).trueHealthbar$data();
        if (!data.visible) {
            return;
        }
        HealthBarConfig config = TrueHealthBarClient.config();
        float pixel = PIXEL * config.scale() / 100.0F;
        poseStack.pushPose();
        poseStack.translate(data.x, data.y + LIFT, data.z);
        poseStack.rotate(camera.orientation);
        poseStack.scale(pixel, -pixel, pixel);
        poseStack.translate(config.offsetX(), -config.offsetY(), 0.0F);
        WorldSink sink = new WorldSink(poseStack, collector);
        BarLayout.layout(data.type, config.healthText() == HealthText.Mode.COUNT, data.health, data.max, data.drainHealth, config.showBar(), data.text, data.name, sink);
        sink.flush();
        poseStack.popPose();
        barsSubmitted++;
    }

    private static RenderType renderType(BarLayout.Texture texture) {
        return RENDER_TYPES.computeIfAbsent(texture, t -> RenderTypes.text(TEXTURES.get(t)));
    }

    /** Collects the sprites of one bar and submits them per texture, back to front. */
    private static final class WorldSink implements BarLayout.Sink {
        private final PoseStack poseStack;
        private final SubmitNodeCollector collector;
        private final Font font = Minecraft.getInstance().font;
        private final java.util.List<Sprite> sprites = new java.util.ArrayList<>();
        private int layer;

        WorldSink(PoseStack poseStack, SubmitNodeCollector collector) {
            this.poseStack = poseStack;
            this.collector = collector;
        }

        @Override
        public void sprite(BarLayout.Texture texture, int x, int y, int width, int height, int u0, int v0, int u1, int v1, int argb) {
            float z = ++layer * LAYER_STEP;
            sprites.add(new Sprite(texture, x, y, x + width, y + height, (float) u0 / texture.width,
                    (float) v0 / texture.height, (float) u1 / texture.width, (float) v1 / texture.height, z, argb));
        }

        @Override
        public int textWidth(String text) {
            return font.width(text);
        }

        @Override
        public void text(String text, float centerX, float top, float scale, int argb) {
            poseStack.pushPose();
            poseStack.translate(centerX, top, (layer + 2) * LAYER_STEP);
            poseStack.scale(scale, scale, 1.0F);
            FormattedCharSequence sequence = FormattedCharSequence.forward(text, Style.EMPTY);
            collector.order(10).submitText(poseStack, -font.width(text) / 2.0F, 0.0F, sequence, true,
                    Font.DisplayMode.NORMAL, FULL_BRIGHT, argb, 0, 0);
            poseStack.popPose();
        }

        void flush() {
            for (BarLayout.Texture texture : BarLayout.Texture.values()) {
                java.util.List<Sprite> mine = new java.util.ArrayList<>();
                for (Sprite sprite : sprites) {
                    if (sprite.texture() == texture) {
                        mine.add(sprite);
                    }
                }
                if (mine.isEmpty()) {
                    continue;
                }
                collector.order(1).submitCustomGeometry(poseStack, renderType(texture), (pose, consumer) -> {
                    for (Sprite s : mine) {
                        quad(pose, consumer, s);
                    }
                });
            }
        }

        private static void quad(PoseStack.Pose pose, VertexConsumer consumer, Sprite s) {
            int a = s.argb() >>> 24;
            int r = s.argb() >> 16 & 0xFF;
            int g = s.argb() >> 8 & 0xFF;
            int b = s.argb() & 0xFF;
            consumer.addVertex(pose, s.x0(), s.y0(), s.z()).setColor(r, g, b, a).setUv(s.u0(), s.v0()).setLight(FULL_BRIGHT);
            consumer.addVertex(pose, s.x0(), s.y1(), s.z()).setColor(r, g, b, a).setUv(s.u0(), s.v1()).setLight(FULL_BRIGHT);
            consumer.addVertex(pose, s.x1(), s.y1(), s.z()).setColor(r, g, b, a).setUv(s.u1(), s.v1()).setLight(FULL_BRIGHT);
            consumer.addVertex(pose, s.x1(), s.y0(), s.z()).setColor(r, g, b, a).setUv(s.u1(), s.v0()).setLight(FULL_BRIGHT);
        }
    }

    private record Sprite(BarLayout.Texture texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1,
                          float v1, float z, int argb) {
    }
}

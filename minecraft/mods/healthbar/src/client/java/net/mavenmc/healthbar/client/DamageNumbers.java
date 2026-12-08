package net.mavenmc.healthbar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.random.RandomGenerator;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.config.DamageColors;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.mavenmc.healthbar.numbers.FloatingNumber;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Damage numbers (HB2, spec 13.3): the client compares every living entity's health with the last tick; a drop
 * spawns a rising number. Works on every server – nothing is sent. Drawn in the world with the vanilla font, full
 * bright, without shadow.
 */
public final class DamageNumbers {
    /** Numbers only for entities within 48 blocks of the player. */
    private static final double RANGE_SQR = 48.0 * 48.0;
    private static final float SCALE = 0.025F;
    private static final int FULL_BRIGHT = 0xF000F0;
    /** The True Weapons training dummy shows its own numbers (owner decision Q11). */
    private static final String TRAINING_DUMMY = "true_weapons:training_dummy";

    private static final ArrayDeque<FloatingNumber> NUMBERS = new ArrayDeque<>();
    private static Int2FloatOpenHashMap lastHealth = new Int2FloatOpenHashMap();
    private static Int2FloatOpenHashMap nextHealth = new Int2FloatOpenHashMap();
    private static final RandomGenerator RANDOM = RandomGenerator.getDefault();
    private static int spawned;

    static {
        lastHealth.defaultReturnValue(Float.NaN);
        nextHealth.defaultReturnValue(Float.NaN);
    }

    private DamageNumbers() {
    }

    /** Numbers currently flying (client game test). */
    public static int active() {
        return NUMBERS.size();
    }

    /** Numbers spawned so far (client game test). */
    public static int spawned() {
        return spawned;
    }

    static void clear() {
        NUMBERS.clear();
        lastHealth.clear();
        nextHealth.clear();
    }

    /** Most numbers at once, like vanilla particles: all 256, decreased 64, minimal 16. */
    private static int limit(Minecraft minecraft) {
        return switch (minecraft.options.particles().get().ordinal()) {
            case 0 -> 256;
            case 1 -> 64;
            default -> 16;
        };
    }

    /** Once per client tick: moves the numbers and spawns new ones for health drops. */
    static void tick(Minecraft minecraft, HealthBarConfig config) {
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            clear();
            return;
        }
        if (!minecraft.isPaused()) {
            FloatingNumber.Ground ground = (x, y, z) -> {
                BlockPos pos = BlockPos.containing(x, y, z);
                return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
            };
            for (Iterator<FloatingNumber> it = NUMBERS.iterator(); it.hasNext(); ) {
                if (!it.next().tick(ground)) {
                    it.remove();
                }
            }
        }
        if (!config.damageNumbers()) {
            lastHealth.clear();
            return;
        }
        nextHealth.clear();
        Camera mainCamera = minecraft.getEntityRenderDispatcher().camera;
        Vec3 camera = mainCamera == null ? minecraft.player.getEyePosition() : mainCamera.position();
        int limit = limit(minecraft);
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living.distanceToSqr(minecraft.player) > RANGE_SQR) {
                continue;
            }
            float health = living.getHealth();
            nextHealth.put(living.getId(), health);
            float before = lastHealth.get(living.getId());
            if (Float.isNaN(before) || health >= before) {
                continue;
            }
            if (living == minecraft.player && !config.playerDamage()) {
                continue;
            }
            if (TRAINING_DUMMY.equals(BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).toString())) {
                continue;
            }
            float damage = before - health;
            Vec3 toEntity = living.position().subtract(camera).normalize();
            Vec3 motion = living.getDeltaMovement();
            while (NUMBERS.size() >= limit) {
                NUMBERS.pollFirst();
            }
            NUMBERS.addLast(FloatingNumber.spawn(HealthText.number(damage), DamageColors.forDamage(damage, config),
                    living.getX(), living.getY() + living.getBbHeight(), living.getZ(),
                    new double[]{motion.x, motion.y, motion.z}, toEntity.x, toEntity.z, living.getBbWidth(), RANDOM));
            spawned++;
        }
        Int2FloatOpenHashMap swap = lastHealth;
        lastHealth = nextHealth;
        nextHealth = swap;
    }

    /** Fabric level render event: submits every number as camera-facing text. */
    static void submit(SubmitNodeCollector collector) {
        if (NUMBERS.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Camera camera = minecraft.getEntityRenderDispatcher().camera;
        if (camera == null) {
            return;
        }
        Vec3 cam = camera.position();
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Font font = minecraft.font;
        PoseStack poseStack = new PoseStack();
        for (FloatingNumber number : NUMBERS) {
            double x = number.xo + (number.x - number.xo) * partial - cam.x;
            double y = number.yo + (number.y - number.yo) * partial - cam.y;
            double z = number.zo + (number.z - number.zo) * partial - cam.z;
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            poseStack.rotate(camera.rotation());
            poseStack.scale(SCALE, -SCALE, SCALE);
            FormattedCharSequence text = FormattedCharSequence.forward(number.text, Style.EMPTY);
            collector.order(10).submitText(poseStack, -font.width(number.text) / 2.0F, 0.0F, text, false,
                    Font.DisplayMode.NORMAL, FULL_BRIGHT, number.color, 0, 0);
            poseStack.popPose();
        }
    }
}

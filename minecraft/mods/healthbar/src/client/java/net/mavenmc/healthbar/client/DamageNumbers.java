package net.mavenmc.healthbar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.random.RandomGenerator;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.bar.NumberFont;
import net.mavenmc.healthbar.config.DamageColors;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.mavenmc.healthbar.numbers.FloatingNumber;
import net.mavenmc.healthbar.numbers.NumberFilter;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Damage numbers (HB2, spec 13.3 and 15): the client compares every living entity's health with the last tick; a
 * drop spawns a rising number, a rise a green healing number (optional). By default only the own hits count. Works on every server – nothing is sent. Drawn in the world with the vanilla font, full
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
    /** Client tick counter and the last tick the attack key was down (own melee hits). */
    private static long ticks;
    private static long lastAttack = Long.MIN_VALUE / 4;
    /** Positions of the own projectiles in the last tick (x, y, z, …). */
    private static double[] lastProjectiles = new double[0];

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
        ServerHits.listen(false);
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
            ServerHits.listen(false);
            lastHealth.clear();
            return;
        }
        ticks++;
        if (minecraft.options.keyAttack.isDown() || minecraft.player.isSwinging()) {
            lastAttack = ticks;
        }
        double[] projectiles = ownProjectiles(minecraft, level);
        boolean exact = minecraft.getSingleplayerServer() != null;
        ServerHits.listen(exact);
        int limit = limit(minecraft);
        if (exact) {
            spawnServerHits(minecraft, level, config, limit);
        }
        nextHealth.clear();

        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living.distanceToSqr(minecraft.player) > RANGE_SQR) {
                continue;
            }
            float health = living.getHealth();
            nextHealth.put(living.getId(), health);
            float before = lastHealth.get(living.getId());
            if (Float.isNaN(before) || health == before) {
                continue;
            }
            if (TRAINING_DUMMY.equals(BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).toString())) {
                continue;
            }
            boolean heal = health > before;
            if (exact && !heal) {
                continue; // singleplayer: damage comes exact from the server hits
            }
            if (heal ? !NumberFilter.showsHealing(config, living == minecraft.player) : !NumberFilter.showsDamage(config, source(minecraft, living, projectiles))) {
                continue;
            }
            float damage = Math.abs(before - health);
            String number = HealthText.damage(damage, config.numberDecimals());
            String text = heal ? "+" + number : number;
            int color = heal ? 0xFF000000 | Math.max(0, DamageColors.parse(config.colorHeal())) : DamageColors.forDamage(damage, config);
            spawn(minecraft, living, text, color, limit);
        }
        lastProjectiles = projectiles;
        Int2FloatOpenHashMap swap = lastHealth;
        lastHealth = nextHealth;
        nextHealth = swap;
    }

    /** Singleplayer: one number per real hit, with the exact damage and the exact attacker. */
    private static void spawnServerHits(Minecraft minecraft, ClientLevel level, HealthBarConfig config, int limit) {
        ServerHits.Hit hit;
        while ((hit = ServerHits.poll()) != null) {
            if (!(level.getEntity(hit.entityId()) instanceof LivingEntity living)
                    || living.distanceToSqr(minecraft.player) > RANGE_SQR
                    || TRAINING_DUMMY.equals(BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).toString())) {
                continue;
            }
            NumberFilter.Source source = living == minecraft.player ? NumberFilter.Source.TAKEN
                    : hit.attackerId() == minecraft.player.getId() || ownedByPlayer(level, hit.attackerId(), minecraft)
                    ? NumberFilter.Source.OWN : NumberFilter.Source.OTHER;
            if (!NumberFilter.showsDamage(config, source)) {
                continue;
            }
            // /kill and the void deal "infinite" damage: show what was left instead of a huge number.
            float damage = hit.damage() > 1_000_000.0F ? living.getHealth() : hit.damage();
            spawn(minecraft, living, HealthText.damage(damage, config.numberDecimals()), DamageColors.forDamage(damage, config),
                    limit);
        }
    }

    /** A hit by an entity the player owns that is not a pet: own arrows, tridents … (pets count as others). */
    private static boolean ownedByPlayer(ClientLevel level, int attackerId, Minecraft minecraft) {
        return attackerId >= 0 && level.getEntity(attackerId) instanceof Projectile projectile
                && projectile.getOwner() == minecraft.player;
    }

    private static void spawn(Minecraft minecraft, LivingEntity living, String text, int color, int limit) {
        if (HideHooks.hidden(living)) {
            return;
        }
        Camera mainCamera = minecraft.getEntityRenderDispatcher().camera;
        Vec3 camera = mainCamera == null ? minecraft.player.getEyePosition() : mainCamera.position();
        Vec3 toEntity = living.position().subtract(camera).normalize();
        Vec3 motion = living.getDeltaMovement();
        while (NUMBERS.size() >= limit) {
            NUMBERS.pollFirst();
        }
        NUMBERS.addLast(FloatingNumber.spawn(text, color, living.getX(), living.getY() + living.getBbHeight(),
                living.getZ(), new double[]{motion.x, motion.y, motion.z}, toEntity.x, toEntity.z, living.getBbWidth(), RANDOM));
        spawned++;
    }

    /** Who caused a health loss, as far as the client can tell (own attack key + distance, own projectiles). */
    private static NumberFilter.Source source(Minecraft minecraft, LivingEntity living, double[] projectiles) {
        if (living == minecraft.player) {
            return NumberFilter.Source.TAKEN;
        }
        if (NumberFilter.ownMelee(ticks - lastAttack, living.distanceTo(minecraft.player))) {
            return NumberFilter.Source.OWN;
        }
        double cx = living.getX();
        double cy = living.getY() + living.getBbHeight() / 2.0;
        double cz = living.getZ();
        double reach = NumberFilter.PROJECTILE_RANGE * NumberFilter.PROJECTILE_RANGE;
        for (double[] list : new double[][]{projectiles, lastProjectiles}) {
            for (int i = 0; i + 2 < list.length; i += 3) {
                double dx = list[i] - cx;
                double dy = list[i + 1] - cy;
                double dz = list[i + 2] - cz;
                if (dx * dx + dy * dy + dz * dz <= reach) {
                    return NumberFilter.Source.OWN;
                }
            }
        }
        return NumberFilter.Source.OTHER;
    }

    private static double[] ownProjectiles(Minecraft minecraft, ClientLevel level) {
        double[] out = new double[0];
        int n = 0;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Projectile projectile && projectile.getOwner() == minecraft.player) {
                if (n + 3 > out.length) {
                    out = java.util.Arrays.copyOf(out, Math.max(12, out.length * 2));
                }
                out[n++] = entity.getX();
                out[n++] = entity.getY();
                out[n++] = entity.getZ();
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    /** Fabric level render event: submits every number as camera-facing text. */
    static void submit(SubmitNodeCollector collector) {
        long start = FrameTimer.begin();
        submitNumbers(collector);
        FrameTimer.end(start);
    }

    private static void submitNumbers(SubmitNodeCollector collector) {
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
        Style style = style(TrueHealthBarClient.config().numberFont());
        for (FloatingNumber number : NUMBERS) {
            double x = number.xo + (number.x - number.xo) * partial - cam.x;
            double y = number.yo + (number.y - number.yo) * partial - cam.y;
            double z = number.zo + (number.z - number.zo) * partial - cam.z;
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            poseStack.rotate(camera.rotation());
            float scale = SCALE * TrueHealthBarClient.config().numberScale() / 100.0F;
            poseStack.scale(scale, -scale, scale);
            FormattedCharSequence text = FormattedCharSequence.forward(number.text, style);
            collector.order(10).submitText(poseStack, -font.width(text) / 2.0F, 0.0F, text, false,
                    Font.DisplayMode.NORMAL, FULL_BRIGHT, number.color, 0, 0);
            poseStack.popPose();
        }
    }

    private static final Style BLOCKY = font(NumberFont.BLOCKY);
    private static final Style OUTLINE = font(NumberFont.OUTLINE);

    /** Text style for the chosen number font (HB6). */
    static Style style(NumberFont font) {
        return switch (font) {
            case VANILLA -> Style.EMPTY;
            case BLOCKY -> BLOCKY;
            case OUTLINE -> OUTLINE;
        };
    }

    private static Style font(NumberFont font) {
        return Style.EMPTY.withFont(new FontDescription.Resource(
                Identifier.fromNamespaceAndPath(HealthBarConfig.MOD_ID, font.id())));
    }
}

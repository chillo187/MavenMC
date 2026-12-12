package net.mavenmc.essentials.building;

import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.config.BuildSettings;
import net.mavenmc.essentials.mixin.ArmorStandAccessor;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.Rotations;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Armor stands as in Bedrock Edition (package B4, reference Better Armorstands): arms on every newly placed stand and
 * the 13 Bedrock poses, switched with Shift + right click with an empty hand. No turning (owner decision 2026-12-10).
 * Only on the server; players without the mod use it too.
 */
public final class ArmorStands {
    /** A pose: rotations in degrees as in the Bedrock resource pack ({@code armor_stand.animation.json}). */
    public record Pose(String id, Rotations body, Rotations head, Rotations leftArm, Rotations rightArm, Rotations leftLeg,
                       Rotations rightLeg) {
        public void apply(ArmorStand stand) {
            stand.setBodyPose(body);
            stand.setHeadPose(head);
            stand.setLeftArmPose(leftArm);
            stand.setRightArmPose(rightArm);
            stand.setLeftLegPose(leftLeg);
            stand.setRightLegPose(rightLeg);
        }

        boolean matches(ArmorStand stand) {
            return same(stand.getBodyPose(), body) && same(stand.getHeadPose(), head) && same(stand.getLeftArmPose(), leftArm)
                    && same(stand.getRightArmPose(), rightArm) && same(stand.getLeftLegPose(), leftLeg)
                    && same(stand.getRightLegPose(), rightLeg);
        }
    }

    /** The 13 poses of Bedrock Edition in its order (redstone power 1 to 13). */
    public static final List<Pose> POSES = List.of(
            new Pose("default", new Rotations(0F, 0F, 0F), new Rotations(0F, 0F, 0F), new Rotations(-10F, 0F, -10F), new Rotations(-15F, 0F, 10F), new Rotations(-1F, 0F, -1F), new Rotations(1F, 0F, 1F)),
            new Pose("no_pose", new Rotations(0F, 0F, 0F), new Rotations(0F, 0F, 0F), new Rotations(0F, 0F, 0F), new Rotations(0F, 0F, 0F), new Rotations(0F, 0F, 0F), new Rotations(0F, 0F, 0F)),
            new Pose("solemn", new Rotations(0F, 0F, 2F), new Rotations(15F, 0F, 0F), new Rotations(-30F, 15F, 15F), new Rotations(-60F, -20F, -10F), new Rotations(-1F, 0F, -1F), new Rotations(1F, 0F, 1F)),
            new Pose("athena", new Rotations(0F, 0F, 2F), new Rotations(-5F, 0F, 0F), new Rotations(10F, 0F, -5F), new Rotations(-60F, 20F, -10F), new Rotations(-3F, -3F, -3F), new Rotations(3F, 3F, 3F)),
            new Pose("brandish", new Rotations(0F, 0F, -2F), new Rotations(-15F, 0F, 0F), new Rotations(20F, 0F, -10F), new Rotations(-110F, 50F, 0F), new Rotations(5F, -3F, -3F), new Rotations(-5F, 3F, 3F)),
            new Pose("honor", new Rotations(0F, 0F, 0F), new Rotations(-15F, 0F, 0F), new Rotations(-110F, 35F, 0F), new Rotations(-110F, -35F, 0F), new Rotations(5F, -3F, -3F), new Rotations(-5F, 3F, 3F)),
            new Pose("entertain", new Rotations(0F, 0F, 0F), new Rotations(-15F, 0F, 0F), new Rotations(-110F, -35F, 0F), new Rotations(-110F, 35F, 0F), new Rotations(5F, -3F, -3F), new Rotations(-5F, 3F, 3F)),
            new Pose("salute", new Rotations(0F, 0F, 0F), new Rotations(0F, 0F, 0F), new Rotations(10F, 0F, -5F), new Rotations(-70F, -40F, 0F), new Rotations(-1F, 0F, -1F), new Rotations(1F, 0F, 1F)),
            new Pose("riposte", new Rotations(0F, 0F, 0F), new Rotations(16F, 20F, 0F), new Rotations(4F, 8F, 237F), new Rotations(246F, 0F, 89F), new Rotations(-14F, -18F, -16F), new Rotations(8F, 20F, 4F)),
            new Pose("zombie", new Rotations(0F, 0F, 0F), new Rotations(-10F, 0F, -5F), new Rotations(-105F, 0F, 0F), new Rotations(-100F, 0F, 0F), new Rotations(7F, 0F, 0F), new Rotations(-46F, 0F, 0F)),
            new Pose("cancan_a", new Rotations(0F, 22F, 0F), new Rotations(-5F, 18F, 0F), new Rotations(8F, 0F, -114F), new Rotations(0F, 84F, 111F), new Rotations(-111F, 55F, 0F), new Rotations(0F, 23F, -13F)),
            new Pose("cancan_b", new Rotations(0F, -18F, 0F), new Rotations(-10F, -20F, 0F), new Rotations(0F, 0F, -112F), new Rotations(8F, 90F, 111F), new Rotations(0F, 0F, 13F), new Rotations(-119F, -42F, 0F)),
            new Pose("hero", new Rotations(0F, 8F, 0F), new Rotations(-4F, 67F, 0F), new Rotations(16F, 32F, -8F), new Rotations(-99F, 63F, 0F), new Rotations(0F, -75F, -8F), new Rotations(4F, 63F, 8F)));

    private ArmorStands() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.MENU, TrueEssentials.id("armor_stand"), ArmorStandMenu.TYPE);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!(entity instanceof ArmorStand stand)) {
                return InteractionResult.PASS;
            }
            InteractionResult menu = openMenu(player, level, hand, stand, hit);
            return menu != InteractionResult.PASS ? menu : use(player, level, hand, stand);
        });
        UseBlockCallback.EVENT.register(ArmorStands::useOnPlate);
    }

    private static BuildSettings settings() {
        return TrueEssentials.CONFIG.get().build();
    }

    /** A stand was placed from the item: it gets arms. */
    public static void placed(ArmorStand stand) {
        if (settings().armorStandArms()) {
            stand.setShowArms(true);
        }
    }

    /** Half the width of the base plate (blocks, normal size); the plate is wider than the stand's hit box. */
    private static final double PLATE_HALF_WIDTH = 0.375;

    /**
     * The base plate reaches out past the stand's hit box: a click on that edge (or on the plate between the feet when
     * boots cover the low part of the hit box) hits the block below. Such a click opens the menu as well.
     */
    private static InteractionResult useOnPlate(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || hit.getDirection() != Direction.UP || player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        Vec3 at = hit.getLocation();
        AABB area = new AABB(at.x - PLATE_HALF_WIDTH, at.y - 0.05, at.z - PLATE_HALF_WIDTH,
                at.x + PLATE_HALF_WIDTH, at.y + 0.05, at.z + PLATE_HALF_WIDTH);
        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, area)) {
            double half = PLATE_HALF_WIDTH * (stand.isSmall() ? 0.5 : 1.0);
            if (Math.abs(stand.getY() - at.y) <= 0.05 && Math.abs(at.x - stand.getX()) <= half
                    && Math.abs(at.z - stand.getZ()) <= half) {
                return openMenu(player, level, hand, stand, new EntityHitResult(stand, at));
            }
        }
        return InteractionResult.PASS;
    }

    /** Height of the base plate (blocks, normal size): a click below it hits the plate. */
    private static final double BASE_PLATE = 0.1;

    /**
     * Right click on the base plate (owner request 2026-12-12): opens the stand's inventory ({@link ArmorStandMenu}).
     * Only when the server has the rule on, the player has True Essentials (the menu is unknown to vanilla clients) and
     * no slot of the stand is locked by a map maker. The client only predicts it from the synced rule.
     */
    static InteractionResult openMenu(Player player, Level level, InteractionHand hand, ArmorStand stand, EntityHitResult hit) {
        if (hit == null || hand != InteractionHand.MAIN_HAND || player.isSpectator() || stand.isMarker() || !stand.showBasePlate()
                || hit.getLocation().y - stand.getY() > BASE_PLATE * (stand.isSmall() ? 0.5 : 1.0)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return BuildRules.current().armorStandMenu() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!settings().armorStandMenu() || !(player instanceof ServerPlayer server)
                || !ServerPlayNetworking.canSend(server, BuildRulesPayload.TYPE)
                || ((ArmorStandAccessor) stand).trueEssentials$disabledSlots() != 0) {
            return InteractionResult.PASS;
        }
        server.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ArmorStandMenu(id, inventory, stand), stand.getDisplayName()));
        return InteractionResult.SUCCESS;
    }

    /** The next pose (from the menu's button or Shift + right click); arms are shown, so the pose can be seen. */
    static void nextPose(ArmorStand stand, Player player) {
        Pose next = POSES.get((current(stand) + 1) % POSES.size());
        next.apply(stand);
        stand.setShowArms(true);
        stand.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 0.6F, 1.2F);
        if (player instanceof ServerPlayer server && !(server.containerMenu instanceof ArmorStandMenu)) {
            server.sendOverlayMessage(name(next));
        }
    }

    /** Shift + right click with an empty hand: the next pose (arms are shown, so the pose can be seen). */
    public static InteractionResult use(Player player, Level level, InteractionHand hand, ArmorStand stand) {
        if (!settings().armorStandPoses() || !player.isSecondaryUseActive() || hand != InteractionHand.MAIN_HAND
                || !player.getMainHandItem().isEmpty() || player.isSpectator() || stand.isMarker()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            nextPose(stand, player);
        }
        return InteractionResult.SUCCESS;
    }

    /** Index of the stand's pose, or -1 for one of its own (then the cycle starts with the first). */
    public static int current(ArmorStand stand) {
        for (int i = 0; i < POSES.size(); i++) {
            if (POSES.get(i).matches(stand)) {
                return i;
            }
        }
        return -1;
    }

    /** "Pose: Solemn"; with an English fallback for players without the mod. */
    static Component name(Pose pose) {
        String english = switch (pose.id()) {
            case "default" -> "Default";
            case "no_pose" -> "No pose";
            case "solemn" -> "Solemn";
            case "athena" -> "Athena";
            case "brandish" -> "Brandish";
            case "honor" -> "Honor";
            case "entertain" -> "Entertain";
            case "salute" -> "Salute";
            case "riposte" -> "Riposte";
            case "zombie" -> "Zombie";
            case "cancan_a" -> "Can-can A";
            case "cancan_b" -> "Can-can B";
            case "hero" -> "Hero";
            default -> pose.id();
        };
        return Component.translatableWithFallback("true_essentials.pose", "Pose: %s",
                Component.translatableWithFallback("true_essentials.pose." + pose.id(), english));
    }

    private static boolean same(Rotations a, Rotations b) {
        return Math.abs(a.x() - b.x()) < 0.05F && Math.abs(a.y() - b.y()) < 0.05F && Math.abs(a.z() - b.z()) < 0.05F;
    }
}

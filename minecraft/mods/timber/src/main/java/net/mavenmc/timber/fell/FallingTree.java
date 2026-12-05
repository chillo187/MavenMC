package net.mavenmc.timber.fell;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.timber.mixin.BlockDisplayAccessor;
import net.mavenmc.timber.mixin.DisplayAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One tree falling over: each block is a vanilla block display entity rotating around the base of the trunk,
 * so unmodified clients see the animation. On impact the displays disappear and the drops pop out.
 */
final class FallingTree {
    static final String ENTITY_TAG = "true_timber_falling";

    /** One block of the tree. */
    record Piece(Display.BlockDisplay display, BlockState state, Vector3f offset, List<ItemStack> drops) {
    }

    private final ServerLevel level;
    private final double pivotX;
    private final double pivotY;
    private final double pivotZ;
    private final int dx;
    private final int dz;
    private final BlockPos dropsAt;
    private final List<Piece> pieces = new ArrayList<>();
    private int age;

    /**
     * @param dropsAt fixed drop position (player's feet), or {@code null} to drop where each block lands
     */
    FallingTree(ServerLevel level, BlockPos base, int dx, int dz, BlockPos dropsAt) {
        this.level = level;
        // Pivot: bottom edge of the chopped log on the side the tree falls to.
        this.pivotX = base.getX() + 0.5 + 0.5 * dx;
        this.pivotY = base.getY();
        this.pivotZ = base.getZ() + 0.5 + 0.5 * dz;
        this.dx = dx;
        this.dz = dz;
        this.dropsAt = dropsAt;
    }

    /** Removes the block from the world and adds it to the animation. */
    void add(BlockPos pos, BlockState state, List<ItemStack> drops) {
        Vector3f offset = new Vector3f((float) (pos.getX() - pivotX), (float) (pos.getY() - pivotY), (float) (pos.getZ() - pivotZ));
        Display.BlockDisplay display = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
        display.setPos(pivotX, pivotY, pivotZ);
        display.addTag(ENTITY_TAG);
        ((BlockDisplayAccessor) display).trueTimber$setBlockState(state);
        ((DisplayAccessor) display).trueTimber$setTransformation(transformation(0.0F, offset));
        level.removeBlock(pos, false);
        pieces.add(new Piece(display, state, offset, drops));
        FallingTrees.track(display);
        level.addFreshEntity(display);
    }

    int size() {
        return pieces.size();
    }


    /** Advances the animation by one tick. Returns {@code false} when the tree has landed. */
    boolean tick() {
        age++;
        if (age <= FallMath.FALL_TICKS && age % FallMath.STEP == 0) {
            float angle = FallMath.angle(age);
            for (Piece piece : pieces) {
                DisplayAccessor display = (DisplayAccessor) piece.display();
                display.trueTimber$setTransformationInterpolationDelay(0);
                display.trueTimber$setTransformationInterpolationDuration(FallMath.STEP);
                display.trueTimber$setTransformation(transformation(angle, piece.offset()));
            }
        }
        if (age >= FallMath.FALL_TICKS + FallMath.STEP) {
            land();
            return false;
        }
        return true;
    }

    /** Impact: remove the displays, burst particles, play sounds and pop the drops. Safe to call twice. */
    void land() {
        Quaternionf flat = FallMath.rotation(FallMath.angle(FallMath.FALL_TICKS), dx, dz);
        boolean soundPlayed = false;
        for (Piece piece : pieces) {
            Vector3f center = FallMath.rotated(flat, new Vector3f(piece.offset()).add(0.5F, 0.5F, 0.5F));
            BlockPos landing = BlockPos.containing(pivotX + center.x(), pivotY + center.y(), pivotZ + center.z());
            for (int lift = 0; lift < 6 && !level.getBlockState(landing).canBeReplaced(); lift++) {
                landing = landing.above();
            }
            FallingTrees.untrack(piece.display());
            if (!piece.display().isRemoved()) {
                piece.display().discard();
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, piece.state()),
                    landing.getX() + 0.5, landing.getY() + 0.5, landing.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
            if (!soundPlayed && !piece.state().is(net.minecraft.tags.BlockTags.LEAVES)) {
                level.playSound(null, landing, piece.state().getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.0F, 0.6F);
                soundPlayed = true;
            }
            BlockPos dropPos = dropsAt == null ? landing : dropsAt;
            for (ItemStack drop : piece.drops()) {
                Block.popResource(level, dropPos, drop);
            }
        }
        pieces.clear();
    }

    private Transformation transformation(float angle, Vector3f offset) {
        Quaternionf rotation = FallMath.rotation(angle, dx, dz);
        return new Transformation(FallMath.rotated(rotation, offset), rotation, new Vector3f(1, 1, 1), new Quaternionf());
    }
}

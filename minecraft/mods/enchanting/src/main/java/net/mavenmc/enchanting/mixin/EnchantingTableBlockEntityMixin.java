package net.mavenmc.enchanting.mixin;

import net.mavenmc.enchanting.table.TableItems;
import net.mavenmc.enchanting.table.TableItemsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The enchanting table keeps its item and lapis (spec 3.2, after Easy Magic): saved with the block, sent to
 * clients (they draw the items floating above the table) and dropped when the table is removed.
 * Why a mixin: the vanilla block entity has no inventory and Fabric API has no way to add one; replacing the
 * block entity type would break other mods and existing worlds.
 */
@Mixin(EnchantingTableBlockEntity.class)
public abstract class EnchantingTableBlockEntityMixin extends BlockEntity implements TableItemsHolder {
    @Unique
    private final TableItems trueEnchanting$items = new TableItems(this);

    private EnchantingTableBlockEntityMixin() {
        super(null, null, null);
    }

    @Override
    public TableItems trueEnchanting$items() {
        return trueEnchanting$items;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void trueEnchanting$save(ValueOutput output, CallbackInfo ci) {
        ContainerHelper.saveAllItems(output, trueEnchanting$items.getItems());
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void trueEnchanting$load(ValueInput input, CallbackInfo ci) {
        trueEnchanting$items.getItems().clear();
        ContainerHelper.loadAllItems(input, trueEnchanting$items.getItems());
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, trueEnchanting$items);
        }
    }
}

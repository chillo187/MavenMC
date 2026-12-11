package net.mavenmc.backpacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The contents of a placed backpack plus the backpack item itself (name and other components), so taking it back gives
 * exactly the same backpack. Hoppers can move items in and out, but never a backpack (no nesting).
 */
public final class BackpackBlockEntity extends BlockEntity implements Container, BackpackMenu.Storage {
    private NonNullList<ItemStack> items;
    private ItemStack backpack = ItemStack.EMPTY;
    private boolean taken;

    public BackpackBlockEntity(BlockPos pos, BlockState state) {
        super(BackpackBlocks.BLOCK_ENTITY, pos, state);
        items = NonNullList.withSize(BackpackSlots.MAX, ItemStack.EMPTY);
    }

    private static BackpackDesign designOf(BlockState state) {
        return state.getBlock() instanceof BackpackBlock block ? block.design() : BackpackDesign.LEATHER;
    }

    @Override
    public BackpackDesign design() {
        return designOf(getBlockState());
    }

    /** Fills this placed backpack from the backpack item that was placed. */
    public void fromItem(ItemStack stack) {
        backpack = stack.copy();
        backpack.setCount(1);
        backpack.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        setChanged();
    }

    /** The backpack item with the current contents. */
    public ItemStack toItem() {
        ItemStack result = backpack.isEmpty() ? new ItemStack(BackpackItems.get(design())) : backpack.copy();
        result.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        return result;
    }

    /** Takes the backpack out of the world: returns the item and empties this block, so nothing drops twice. */
    public ItemStack takeAsItem() {
        ItemStack result = toItem();
        taken = true;
        items.clear();
        return result;
    }

    /** Removed by anything but a player (explosion, piston, command): the backpack drops with its contents. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (!taken && level != null) {
            Block.popResource(level, pos, toItem());
            taken = true;
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(BackpackSlots.MAX, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        backpack = input.read("backpack", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        syncedName = input.getString(SYNCED_NAME).map(net.minecraft.network.chat.Component::literal).orElse(null);
        syncedTools = input.read(SYNCED_TOOLS, ItemStack.OPTIONAL_CODEC.listOf()).orElse(java.util.List.of());
    }

    /** Key of the two shown tools of an installed tool belt in the client sync tag. */
    private static final String SYNCED_TOOLS = "shown_tools";
    /** Client side: the first two tools of the installed tool belt, drawn at the backpack's sides (owner 2026-12-11). */
    private java.util.List<ItemStack> syncedTools = java.util.List.of();

    /** Client side: the tools shown left and right of the placed backpack (empty list when none). */
    public java.util.List<ItemStack> shownTools() {
        return syncedTools;
    }

    /** Server side: the first two tools of an installed, unlocked tool belt that is not hidden by its eye button. */
    private java.util.List<ItemStack> toolsToShow() {
        if (backpack.isEmpty() || !BackpackModule.active(backpack, BackpackModule.TOOL_BELT)) {
            return java.util.List.of();
        }
        ItemStack belt = BackpackModule.installed(backpack, BackpackModule.TOOL_BELT);
        if (ModuleItem.hidden(belt)) {
            return java.util.List.of();
        }
        NonNullList<ItemStack> tools = ModuleItem.contents(belt);
        return java.util.List.of(tools.get(0), tools.get(1));
    }

    /** Key of the name in the small client sync tag (only the name goes to clients, not the contents). */
    private static final String SYNCED_NAME = "custom_name";
    /** Client side: the custom name of the placed backpack, for the name tag (owner decision 2026-12-09). */
    private net.minecraft.network.chat.Component syncedName;

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        net.minecraft.network.chat.Component name = backpack.isEmpty() ? null : backpack.get(DataComponents.CUSTOM_NAME);
        if (name != null) {
            tag.putString(SYNCED_NAME, name.getString());
        }
        java.util.List<ItemStack> tools = toolsToShow();
        if (!tools.isEmpty()) {
            ItemStack.OPTIONAL_CODEC.listOf().encodeStart(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tools)
                    .ifSuccess(encoded -> tag.put(SYNCED_TOOLS, encoded));
        }
        return tag;
    }

    /** The custom name shown above the placed backpack, or null (works on both sides). */
    public net.minecraft.network.chat.Component customName() {
        if (level != null && level.isClientSide()) {
            return syncedName;
        }
        return backpack.isEmpty() ? null : backpack.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        if (!backpack.isEmpty()) {
            output.store("backpack", ItemStack.CODEC, backpack);
        }
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < unlocked() && BackpackRules.mayStore(stack);
    }

    @Override
    public int unlocked() {
        return backpack.isEmpty() ? BackpackSlots.START : BackpackSlots.unlocked(backpack);
    }

    @Override
    public void setUnlocked(int unlocked) {
        if (backpack.isEmpty()) {
            backpack = new ItemStack(BackpackItems.get(design()));
            backpack.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        }
        backpack.set(BackpackSlots.Components.UNLOCKED, unlocked);
        setChanged();
    }

    /** A placed backpack keeps its design (changing it would replace the block). */
    @Override
    public boolean setDesign(BackpackDesign design) {
        return false;
    }

    @Override
    public boolean setDesignPossible() {
        return false;
    }

    @Override
    public ItemStack moduleHolder() {
        if (backpack.isEmpty()) {
            setUnlocked(BackpackSlots.START);
        }
        return backpack;
    }

    @Override
    public void modulesChanged() {
        setChanged();
        // The tools shown at the sides may have changed: send the small sync tag again.
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public void setName(net.minecraft.network.chat.Component name) {
        if (backpack.isEmpty()) {
            setUnlocked(BackpackSlots.START);
        }
        if (name == null) {
            backpack.remove(DataComponents.CUSTOM_NAME);
        } else {
            backpack.set(DataComponents.CUSTOM_NAME, name);
        }
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** The name of the placed backpack (custom name or item name). */
    public net.minecraft.network.chat.Component displayName() {
        return backpack.isEmpty() ? new ItemStack(BackpackItems.get(design())).getHoverName() : backpack.getHoverName();
    }

    @Override
    public boolean stillValid(Player player) {
        return !taken && Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }
}

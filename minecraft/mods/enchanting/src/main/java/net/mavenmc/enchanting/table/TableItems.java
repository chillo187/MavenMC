package net.mavenmc.enchanting.table;

import java.util.Set;
import java.util.WeakHashMap;
import java.util.Collections;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The two enchanting table slots kept in the table itself (spec 3.2, after Easy Magic): item and lapis stay
 * after closing and are shared by everyone who has this table open, so nothing can be duplicated. Every change
 * is saved, sent to nearby clients (floating items) and recomputes the offers of all open menus.
 */
public final class TableItems extends SimpleContainer {
    private final BlockEntity table;
    private final Set<EnchantmentMenu> menus = Collections.newSetFromMap(new WeakHashMap<>());

    public TableItems(BlockEntity table) {
        super(2);
        this.table = table;
    }

    public void open(EnchantmentMenu menu) {
        menus.add(menu);
    }

    public void close(EnchantmentMenu menu) {
        menus.remove(menu);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        table.setChanged();
        if (table.getLevel() != null && !table.getLevel().isClientSide()) {
            table.getLevel().sendBlockUpdated(table.getBlockPos(), table.getBlockState(), table.getBlockState(), 3);
        }
        for (EnchantmentMenu menu : Set.copyOf(menus)) {
            menu.slotsChanged(this);
        }
    }
}

package net.mavenmc.essentials.inventory;

import net.minecraft.world.inventory.ContainerInput;

/** Performs one normal click on a menu slot: directly in the menu on the server, as a click packet on the client. */
@FunctionalInterface
public interface MenuClicker {
    void click(int menuSlot, int button, ContainerInput input);
}

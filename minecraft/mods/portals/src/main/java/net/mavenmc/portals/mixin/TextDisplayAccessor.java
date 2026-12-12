package net.mavenmc.portals.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Text, background and style of a portal name tag's text display (private setters in 26.3, see {@link DisplayAccessor}). */
@Mixin(Display.TextDisplay.class)
public interface TextDisplayAccessor {
    @Invoker("setText")
    void truePortals$setText(Component text);

    @Invoker("setBackgroundColor")
    void truePortals$setBackgroundColor(int color);

    @Invoker("setFlags")
    void truePortals$setFlags(byte flags);
}

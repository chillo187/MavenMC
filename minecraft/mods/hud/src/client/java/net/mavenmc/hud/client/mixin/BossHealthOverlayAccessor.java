package net.mavenmc.hud.client.mixin;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read-only access to the boss bars on screen, so the Inspector can move below them like Jade does.
 * Why a mixin: 26.3 has no public way to read the number of boss bars (approved by the owner 2026-12-10).
 * Only reads the map size; changes nothing.
 */
@Mixin(BossHealthOverlay.class)
public interface BossHealthOverlayAccessor {
    @Accessor("events")
    Map<UUID, LerpingBossEvent> trueHud$events();
}

package net.mavenmc.portals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.stream.Stream;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.portal.PortalForcer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Portal colours (owner rule 2026-12-12): the vanilla portal search only finds portals of the traveller's colour, so a
 * red portal leads to a red one and a purple portal behaves exactly like vanilla. If none is found, vanilla builds a new
 * portal, which then takes the colour (see {@link PortalColors#colorCreatedPortal}). Vanilla has no hook in this search;
 * Portals: Relinked replaces the whole method at HEAD, here only the candidate stream gets one more filter.
 */
@Mixin(PortalForcer.class)
public abstract class PortalForcerMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @ModifyExpressionValue(method = "findClosestPortalPosition", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/village/poi/PoiManager;getInSquare(Ljava/util/function/Predicate;Lnet/minecraft/core/BlockPos;ILnet/minecraft/world/entity/ai/village/poi/PoiManager$Occupancy;)Ljava/util/stream/Stream;"))
    private Stream<PoiRecord> truePortals$sameColorOnly(Stream<PoiRecord> candidates) {
        PortalColor color = PortalColors.travelling();
        return candidates.filter(record -> PortalColors.colorOf(level.getBlockState(record.getPos())) == color);
    }
}

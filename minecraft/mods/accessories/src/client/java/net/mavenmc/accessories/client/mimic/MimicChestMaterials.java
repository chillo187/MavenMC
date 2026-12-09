package net.mavenmc.accessories.client.mimic;

import java.time.Month;
import java.time.MonthDay;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.util.SpecialDates;

/**
 * Chest texture of the Mimic, from Artifacts' MimicChestMaterials (MIT): the vanilla chest, the Christmas chest
 * around Christmas and on April 1st. Artifacts' Quark and Lootr chest textures are left out (mods we do not use).
 */
public class MimicChestMaterials {
    private final boolean isChristmas = SpecialDates.isExtendedChristmas()
            || SpecialDates.dayNow().equals(MonthDay.of(Month.APRIL, 1));

    public SpriteId getChestSprite() {
        return isChristmas ? Sheets.CHEST_CHRISTMAS.single() : Sheets.CHEST_REGULAR.single();
    }
}

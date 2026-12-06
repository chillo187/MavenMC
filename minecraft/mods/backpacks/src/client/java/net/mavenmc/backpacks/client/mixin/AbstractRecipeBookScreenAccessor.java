package net.mavenmc.backpacks.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The recipe book and the panel share the space left of the inventory: opening one closes the other. */
@Mixin(AbstractRecipeBookScreen.class)
public interface AbstractRecipeBookScreenAccessor {
    @Accessor("recipeBookComponent")
    RecipeBookComponent<?> trueBackpacks$recipeBook();

    @Invoker("onRecipeBookButtonClick")
    void trueBackpacks$toggleRecipeBook();
}

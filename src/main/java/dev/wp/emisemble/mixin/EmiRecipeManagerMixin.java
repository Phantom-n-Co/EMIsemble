package dev.wp.emisemble.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.wp.emisemble.utils.EmiVisibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Every list read filters at return, so a recipe disappears the moment its host condition flips. */
@Mixin(targets = "dev.emi.emi.registry.EmiRecipes$Manager")
public abstract class EmiRecipeManagerMixin {
    @ModifyReturnValue(method = {
            "getRecipes()Ljava/util/List;",
            "getRecipes(Ldev/emi/emi/api/recipe/EmiRecipeCategory;)Ljava/util/List;",
            "getRecipesByInput(Ldev/emi/emi/api/stack/EmiStack;)Ljava/util/List;",
            "getRecipesByOutput(Ldev/emi/emi/api/stack/EmiStack;)Ljava/util/List;"
    }, at = @At("RETURN"))
    private List<EmiRecipe> emiNatives$filterHidden(List<EmiRecipe> recipes) {
        return EmiVisibility.visible(recipes);
    }
}

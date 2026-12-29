package dev.wp.emisemble.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.wp.emisemble.utils.EmiVisibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = EmiApi.class, remap = false)
public abstract class EmiApiMixin {
    @SuppressWarnings("unchecked")
    @ModifyExpressionValue(method = "displayUses", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;getOrDefault(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object emiNatives$filterWorkstation(Object recipes) {
        return EmiVisibility.visible((List<EmiRecipe>) recipes);
    }
}

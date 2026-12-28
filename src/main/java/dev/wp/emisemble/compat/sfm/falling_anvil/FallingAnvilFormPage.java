package dev.wp.emisemble.compat.sfm.falling_anvil;

import ca.teamdman.sfm.common.recipe.PrintingPressRecipe;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.compat.sfm.printing_press.PrintingPressEmiRecipe;
import dev.wp.emisemble.utils.EmiRecipes;
import dev.wp.emisemble.utils.RecipeSlots;
import net.minecraft.resources.ResourceLocation;

/** The forming page: the item, the block it is pressed into, and the form that comes out of the anvil. */
final class FallingAnvilFormPage extends BasicEmiRecipe {
    private final EmiIngredient reference;
    private final EmiIngredient form;
    private final EmiIngredient block;

    FallingAnvilFormPage(ResourceLocation parentId, PrintingPressRecipe parent, EmiIngredient block) {
        super(FallingAnvilCategory.CATEGORY, EmiRecipes.synthetic(ResourceLocation.fromNamespaceAndPath(
                        parentId.getNamespace(), "falling_anvil/form/" + parentId.getPath())),
                FallingAnvilCategory.WIDTH, FallingAnvilCategory.HEIGHT);
        this.reference = EmiIngredient.of(parent.form());
        this.form = PrintingPressEmiRecipe.forms(parent.form());
        this.block = block;

        inputs.add(reference);
        inputs.add(block);
        catalysts.add(FallingAnvilCategory.ANVILS);
        outputs.addAll(form.getEmiStacks());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // Same look as the printing press: the ingredients and the workstation carry EMI's slot frame, the result does not.
        RecipeSlots.addFramed(widgets, FallingAnvilCategory.ANVILS, 0, 0);
        RecipeSlots.addFramed(widgets, reference, 0, 18);
        RecipeSlots.addFramed(widgets, block, 0, 36);
        RecipeSlots.add(widgets, form, 50, 18).recipeContext(this);
    }
}

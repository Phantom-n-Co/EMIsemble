package dev.wp.emisemble.compat.sfm.printing_press;

import ca.teamdman.sfm.common.item.FormItem;
import ca.teamdman.sfm.common.recipe.PrintingPressRecipe;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ListEmiIngredient;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.utils.RecipeSlots;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Arrays;
import java.util.List;

/** One printing press page: the form, the ink and the paper, then the printed copies. */
public final class PrintingPressEmiRecipe extends BasicEmiRecipe {
    private final EmiIngredient form;
    private final EmiIngredient ink;
    private final EmiIngredient paper;
    private final EmiIngredient copies;

    PrintingPressEmiRecipe(ResourceLocation id, PrintingPressRecipe recipe) {
        super(PrintingPressCategory.CATEGORY, id, PrintingPressCategory.WIDTH, PrintingPressCategory.HEIGHT);
        this.form = forms(recipe.form());
        this.ink = EmiIngredient.of(recipe.ink());
        this.paper = EmiIngredient.of(recipe.paper());
        this.copies = EmiIngredient.of(recipe.form());

        catalysts.add(form);
        inputs.add(paper);
        inputs.add(ink);
        outputs.addAll(copies.getEmiStacks());
    }

    public static EmiIngredient forms(Ingredient references) {
        List<EmiStack> forms = Arrays.stream(references.getItems())
                .map(FormItem::createFormFromReference)
                .map(EmiStack::of)
                .toList();
        if (forms.isEmpty()) {
            return EmiStack.EMPTY;
        }
        return forms.size() == 1 ? forms.getFirst() : new ListEmiIngredient(forms, 1);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // The host frames these three slots with the standard slot background and leaves the output bare.
        RecipeSlots.addFramed(widgets, form, 0, 0);
        RecipeSlots.addFramed(widgets, ink, 0, 18);
        RecipeSlots.addFramed(widgets, paper, 0, 36);
        RecipeSlots.add(widgets, copies, 25, 18).recipeContext(this);
    }
}

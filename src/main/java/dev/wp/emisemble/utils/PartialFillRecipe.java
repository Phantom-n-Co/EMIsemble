package dev.wp.emisemble.utils;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/** A page whose fill leaves an input to the player, or picks its items by what the player holds. */
public interface PartialFillRecipe extends EmiRecipe {
    /** What the fill places, or {@code null} when the inventory cannot pay for it. */
    @Nullable
    EmiRecipe filled(EmiPlayerInventory inventory);

    static EmiRecipe filled(EmiRecipe page, List<EmiIngredient> inputs) {
        return new Filled(page, inputs);
    }

    final class Filled extends BasicEmiRecipe {
        private Filled(EmiRecipe page, List<EmiIngredient> inputs) {
            super(page.getCategory(), page.getId(), page.getDisplayWidth(), page.getDisplayHeight());
            this.inputs.addAll(inputs);
            this.outputs.addAll(page.getOutputs());
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {}
    }
}

package dev.wp.emisemble.utils;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

public interface MachineRecipeHandler<T extends AbstractContainerMenu> extends StandardRecipeHandler<T> {
    @Override
    default boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        return fill(recipe, context, context.getDestination());
    }

    default boolean fill(EmiRecipe recipe, EmiCraftContext<T> context, EmiCraftContext.Destination destination) {
        int laidOut = 0;
        for (Slot slot : getCraftingSlots(context.getScreenHandler())) {
            if (slot != null) {
                laidOut = Math.max(laidOut, slot.getItem().getCount());
            }
        }
        int amount = Math.min(context.getAmount(), Integer.MAX_VALUE - laidOut);
        return StandardRecipeHandler.super.craft(recipe, new EmiCraftContext<>(context.getScreen(),
                context.getInventory(), context.getType(), destination, amount));
    }
}

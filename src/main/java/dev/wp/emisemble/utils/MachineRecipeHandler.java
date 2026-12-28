package dev.wp.emisemble.utils;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

public interface MachineRecipeHandler<T extends AbstractContainerMenu> extends StandardRecipeHandler<T> {
    @Override
    default boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
        EmiRecipe filled = filled(recipe, context);
        return filled != null && StandardRecipeHandler.super.canCraft(filled, context);
    }

    @Override
    default boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        T menu = context.getScreenHandler();
        Slot output = getOutputSlot(menu);
        EmiCraftContext.Destination destination = context.getDestination();
        if (destination == EmiCraftContext.Destination.NONE || output == null
                || output.getContainerSlot() == output.index) {
            return fill(recipe, context, destination);
        }
        if (!fill(recipe, context, EmiCraftContext.Destination.NONE)) {
            return false;
        }
        if (destination == EmiCraftContext.Destination.CURSOR) {
            ClickSlots.pickup(menu, output);
        } else {
            ClickSlots.quickMove(menu, output);
        }
        return true;
    }

    default boolean fill(EmiRecipe recipe, EmiCraftContext<T> context, EmiCraftContext.Destination destination) {
        EmiRecipe filled = filled(recipe, context);
        if (filled == null) {
            return false;
        }
        int laidOut = 0;
        for (Slot slot : getCraftingSlots(context.getScreenHandler())) {
            if (slot != null) {
                laidOut = Math.max(laidOut, slot.getItem().getCount());
            }
        }
        int amount = Math.min(context.getAmount(), Integer.MAX_VALUE - laidOut);
        return StandardRecipeHandler.super.craft(filled, new EmiCraftContext<>(context.getScreen(),
                context.getInventory(), context.getType(), destination, amount));
    }

    private static EmiRecipe filled(EmiRecipe recipe, EmiCraftContext<?> context) {
        return recipe instanceof PartialFillRecipe page ? page.filled(context.getInventory()) : recipe;
    }
}

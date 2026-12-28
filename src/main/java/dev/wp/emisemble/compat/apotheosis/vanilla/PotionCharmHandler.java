package dev.wp.emisemble.compat.apotheosis.vanilla;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.wp.emisemble.utils.MachineRecipeHandler;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;

import java.util.List;

final class PotionCharmHandler implements MachineRecipeHandler<CraftingMenu> {
    private static final int RESULT = 0;
    private static final int GRID_START = 1;
    private static final int GRID_END = 10;

    @Override
    public List<Slot> getInputSources(CraftingMenu menu) {
        return menu.slots.subList(GRID_START, menu.slots.size());
    }

    @Override
    public List<Slot> getCraftingSlots(CraftingMenu menu) {
        return menu.slots.subList(GRID_START, GRID_END);
    }

    @Override
    public Slot getOutputSlot(CraftingMenu menu) {
        return menu.slots.get(RESULT);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe instanceof PotionCharmPage;
    }
}

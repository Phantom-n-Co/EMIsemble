package dev.wp.emisemble.utils;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

public final class Remainders {
    private Remainders() {}

    public static EmiIngredient kept(EmiIngredient ingredient, Predicate<ItemStack> kept) {
        for (EmiStack stack : ingredient.getEmiStacks()) {
            if (kept.test(stack.getItemStack())) {
                stack.setRemainder(stack.copy());
            }
        }
        return ingredient;
    }

    public static boolean isWornTool(ItemStack stack) {
        return stack.isDamageableItem() && stack.hasCraftingRemainingItem()
                && stack.getCraftingRemainingItem().is(stack.getItem());
    }
}

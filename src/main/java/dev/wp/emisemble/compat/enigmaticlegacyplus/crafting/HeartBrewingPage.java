package dev.wp.emisemble.compat.enigmaticlegacyplus.crafting;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.utils.EmiRecipes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import java.util.List;

final class HeartBrewingPage extends BasicEmiRecipe {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/container/brewing_stand.png");
    private static final int BOTTLES = 3;

    private final EmiStack bottle;
    private final EmiIngredient heart;
    private final EmiStack result;

    HeartBrewingPage(ResourceLocation id, EmiStack bottle, EmiIngredient heart, EmiStack result) {
        super(VanillaEmiRecipeCategories.BREWING, id, 120, 61);
        this.bottle = bottle;
        this.heart = heart;
        this.result = result;
        inputs.add(bottle.copy().setAmount(BOTTLES));
        inputs.add(heart);
        outputs.add(result.copy().setAmount(BOTTLES));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addTexture(BACKGROUND, 0, 0, 103, 61, 16, 14);
        widgets.addAnimatedTexture(BACKGROUND, 81, 2, 9, 28, 176, 0, 1000 * 20, false, false, false)
                .tooltip(EmiRecipes.tooltip(List.of(Component.translatable("emi.cooking.time", 20))));
        widgets.addAnimatedTexture(BACKGROUND, 47, 0, 12, 29, 185, 0, 700, false, true, false);
        widgets.addTexture(BACKGROUND, 44, 30, 18, 4, 176, 29);
        widgets.addSlot(EmiStack.of(Items.BLAZE_POWDER), 0, 2).drawBack(false);
        widgets.addSlot(bottle, 39, 36).drawBack(false);
        widgets.addSlot(heart, 62, 2).drawBack(false);
        widgets.addSlot(result, 85, 36).drawBack(false).recipeContext(this);
    }
}

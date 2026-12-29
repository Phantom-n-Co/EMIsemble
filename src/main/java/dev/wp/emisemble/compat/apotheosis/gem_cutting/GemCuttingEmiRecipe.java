package dev.wp.emisemble.compat.apotheosis.gem_cutting;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.socket.gem.cutting.BasicGemCuttingRecipe;
import dev.shadowsoffire.apotheosis.socket.gem.cutting.GemCuttingRecipe;
import dev.shadowsoffire.apotheosis.socket.gem.cutting.PurityUpgradeRecipe;
import dev.wp.emisemble.utils.AlphaTextures;
import dev.wp.emisemble.utils.CyclingIngredient;
import dev.wp.emisemble.utils.RecipeSlots;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class GemCuttingEmiRecipe extends BasicEmiRecipe {
    private static final int BASE_X = 48;
    private static final int TOP_X = 48;
    private static final int LEFT_X = 19;
    private static final int RIGHT_X = 76;
    private static final int SOCKET_Y = 56;
    private static final int BASE_Y = 37;
    private static final int TOP_Y = 4;
    private static final int OUTPUT_X = 117;
    private static final int OUTPUT_Y = 35;

    private final RecipeHolder<? extends GemCuttingRecipe> holder;
    private final EmiIngredient base;
    private final EmiIngredient top;
    private final EmiIngredient left;
    private final EmiIngredient right;
    private final EmiIngredient output;
    private final Purity cyclePurity;

    private GemCuttingEmiRecipe(RecipeHolder<? extends GemCuttingRecipe> holder, EmiIngredient base,
                                EmiIngredient top, EmiIngredient left, EmiIngredient right,
                                EmiIngredient output, List<EmiStack> outputs, Purity cyclePurity) {
        super(GemCuttingCompat.CATEGORY, holder.id(), GemCuttingCompat.WIDTH, GemCuttingCompat.HEIGHT);
        this.holder = holder;
        this.base = base;
        this.top = top;
        this.left = left;
        this.right = right;
        this.output = output;
        this.cyclePurity = cyclePurity;
        inputs.addAll(List.of(base, top, left, right));
        this.outputs.addAll(outputs);
    }

    static GemCuttingEmiRecipe basic(RecipeHolder<GemCuttingRecipe> holder, BasicGemCuttingRecipe recipe) {
        EmiStack output = EmiStack.of(recipe.output());
        return new GemCuttingEmiRecipe(holder,
                EmiIngredient.of(recipe.base()),
                GemCuttingIngredients.sized(recipe.top()),
                GemCuttingIngredients.sized(recipe.left()),
                GemCuttingIngredients.sized(recipe.right()),
                output,
                output.isEmpty() ? List.of() : List.of(output),
                null);
    }

    static GemCuttingEmiRecipe purityUpgrade(RecipeHolder<GemCuttingRecipe> holder, PurityUpgradeRecipe recipe) {
        Purity result = recipe.purity().next();
        return new GemCuttingEmiRecipe(holder,
                GemCuttingIngredients.gems(recipe.purity()),
                GemCuttingIngredients.gems(recipe.purity()),
                GemCuttingIngredients.sized(recipe.left()),
                GemCuttingIngredients.sized(recipe.right()),
                GemCuttingIngredients.cycling(GemCuttingIngredients.upgraded(recipe.purity(), result)),
                GemCuttingIngredients.upgraded(recipe.purity(), result),
                recipe.purity());
    }

    @Nullable
    GemCuttingEmiRecipe payable(EmiPlayerInventory inventory) {
        EmiIngredient lower = cyclePurity == null ? base : pair(inventory);
        if (lower == null) {
            return null;
        }
        GemCuttingEmiRecipe page = new GemCuttingEmiRecipe(holder, lower,
                cyclePurity == null ? CyclingIngredient.payable(top, inventory) : lower,
                CyclingIngredient.payable(left, inventory), CyclingIngredient.payable(right, inventory),
                output, outputs, cyclePurity);
        return inventory.canCraft(page) ? page : null;
    }

    @Nullable
    private EmiStack pair(EmiPlayerInventory inventory) {
        for (EmiStack gem : base.getEmiStacks()) {
            EmiStack held = inventory.inventory.get(gem);
            if (held != null && held.getAmount() >= 2) {
                return gem;
            }
        }
        return null;
    }

    @Override
    public RecipeHolder<?> getBackingRecipe() {
        return holder;
    }

    @Override
    public boolean supportsRecipeTree() {
        return cyclePurity == null && super.supportsRecipeTree();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        AlphaTextures.add(widgets, GemCuttingCompat.TEXTURE, GemCuttingCompat.SHEET,
                0, 0, GemCuttingCompat.WIDTH, GemCuttingCompat.HEIGHT, 0, 0);
        if (cyclePurity == null) {
            RecipeSlots.add(widgets, base, BASE_X, BASE_Y);
            RecipeSlots.add(widgets, top, TOP_X, TOP_Y);
        } else {
            EmiIngredient gems = GemCuttingIngredients.cycling(GemCuttingIngredients.gemsAt(cyclePurity));
            RecipeSlots.add(widgets, gems, BASE_X, BASE_Y);
            RecipeSlots.add(widgets, gems, TOP_X, TOP_Y);
        }
        RecipeSlots.add(widgets, left, LEFT_X, SOCKET_Y);
        RecipeSlots.add(widgets, right, RIGHT_X, SOCKET_Y);
        if (cyclePurity == null) {
            RecipeSlots.add(widgets, output, OUTPUT_X, OUTPUT_Y).recipeContext(this);
        } else {
            RecipeSlots.add(widgets,
                    GemCuttingIngredients.cycling(GemCuttingIngredients.upgraded(cyclePurity, cyclePurity.next())),
                    OUTPUT_X, OUTPUT_Y).recipeContext(this);
        }
    }
}

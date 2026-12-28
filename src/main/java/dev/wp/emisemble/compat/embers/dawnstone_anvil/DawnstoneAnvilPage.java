package dev.wp.emisemble.compat.embers.dawnstone_anvil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.rekindled.embers.recipe.IDawnstoneAnvilRecipe;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.compat.embers.EmbersCompat;
import dev.wp.emisemble.utils.AlphaTextures;
import dev.wp.emisemble.utils.CyclingIngredient;
import dev.wp.emisemble.utils.RecipeSlots;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class DawnstoneAnvilPage extends BasicEmiRecipe {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(DawnstoneAnvilCategory.NAMESPACE, "textures/gui/jei_dawnstone_anvil.png");
    private static final int SHEET = 256;
    private static final int WIDTH = 110;
    private static final int HEIGHT = 58;
    private static final int TOP_X = 22;
    private static final int TOP_Y = 19;
    private static final int BOTTOM_X = 22;
    private static final int BOTTOM_Y = 37;
    private static final int OUTPUT_X = 77;
    private static final int OUTPUT_Y = 28;

    private final List<ItemStack> tops;
    private final List<ItemStack> bottoms;
    private final List<ItemStack> results;

    public DawnstoneAnvilPage(ResourceLocation id, List<IDawnstoneAnvilRecipe> variants) {
        super(DawnstoneAnvilCategory.CATEGORY, id, WIDTH, HEIGHT);
        this.tops = row(variants, IDawnstoneAnvilRecipe::getDisplayInputTop);
        this.bottoms = row(variants, IDawnstoneAnvilRecipe::getDisplayInputBottom);
        this.results = row(variants, IDawnstoneAnvilRecipe::getDisplayOutput);
        if (!tops.isEmpty()) {
            this.inputs.add(EmbersCompat.items(tops));
        }
        if (!bottoms.isEmpty()) {
            this.inputs.add(EmbersCompat.items(bottoms));
        }
        for (ItemStack stack : results) {
            this.outputs.add(EmiStack.of(stack));
        }
    }

    @Override
    public boolean supportsRecipeTree() {
        return results.size() <= 1 && super.supportsRecipeTree();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        AlphaTextures.add(widgets, TEXTURE, SHEET, 0, 0, WIDTH, HEIGHT, 0, 0);
        slot(widgets, tops, TOP_X, TOP_Y).recipeContext(this);
        slot(widgets, bottoms, BOTTOM_X, BOTTOM_Y);
        slot(widgets, results, OUTPUT_X, OUTPUT_Y).recipeContext(this);
    }

    private static SlotWidget slot(WidgetHolder widgets, List<ItemStack> stacks, int x, int y) {
        if (stacks.isEmpty()) {
            return RecipeSlots.addEmpty(widgets, x, y);
        }
        return RecipeSlots.addFramed(widgets, CyclingIngredient.fromItems(stacks), x, y);
    }

    private static List<ItemStack> row(List<IDawnstoneAnvilRecipe> variants,
            Function<IDawnstoneAnvilRecipe, List<ItemStack>> accessor) {
        List<List<ItemStack>> lists = new ArrayList<>(variants.size());
        for (IDawnstoneAnvilRecipe variant : variants) {
            lists.add(nonEmpty(accessor.apply(variant)));
        }
        List<ItemStack> shared = lists.isEmpty() ? List.of() : lists.getFirst();
        boolean constant = true;
        for (List<ItemStack> list : lists) {
            if (!same(list, shared)) {
                constant = false;
                break;
            }
        }
        if (constant) {
            return shared;
        }
        List<ItemStack> stacks = new ArrayList<>(lists.size());
        for (List<ItemStack> list : lists) {
            if (!list.isEmpty()) {
                stacks.add(list.getFirst());
            }
        }
        return stacks;
    }

    private static List<ItemStack> nonEmpty(List<ItemStack> stacks) {
        List<ItemStack> nonEmpty = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                nonEmpty.add(stack);
            }
        }
        return nonEmpty;
    }

    private static boolean same(List<ItemStack> first, List<ItemStack> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (int i = 0; i < first.size(); i++) {
            if (!ItemStack.isSameItemSameComponents(first.get(i), second.get(i))) {
                return false;
            }
        }
        return true;
    }
}

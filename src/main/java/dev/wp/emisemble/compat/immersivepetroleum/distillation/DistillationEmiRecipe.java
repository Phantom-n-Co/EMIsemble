package dev.wp.emisemble.compat.immersivepetroleum.distillation;

import blusunrize.immersiveengineering.api.crafting.StackWithChance;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.compat.immersiveengineering.IeText;
import dev.wp.emisemble.compat.immersivepetroleum.IpText;
import dev.wp.emisemble.utils.FluidTanks;
import dev.wp.emisemble.utils.RecipeSlots;
import flaxbeard.immersivepetroleum.api.crafting.DistillationTowerRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** One distillation page: one fluid in, the fluid fractions and the optional item byproduct out. */
public final class DistillationEmiRecipe extends BasicEmiRecipe {
    private static final int IN_X = 11;
    private static final int IN_Y = 22;
    private static final int IN_WIDTH = 16;
    private static final int IN_HEIGHT = 47;
    private static final int OUT_X = 47;
    private static final int OUT_BOTTOM = 52;
    private static final int OUT_WIDTH = 16;
    private static final int OUT_HEIGHT = 47;
    private static final int ITEM_X = 77;
    private static final int ITEM_Y = 37;

    private final EmiIngredient input;
    private final List<EmiIngredient> fluidsOut = new ArrayList<>();
    private final List<EmiStack> fluidOutStacks = new ArrayList<>();
    private final EmiIngredient itemsOut;
    private final List<EmiStack> itemStacks;
    private final int time;
    private final int energyPerTick;

    public DistillationEmiRecipe(EmiRecipeCategory category, ResourceLocation id, DistillationTowerRecipe recipe) {
        super(category, id, DistillationCategory.WIDTH, DistillationCategory.HEIGHT);
        this.input = FluidTanks.of(recipe.getInputFluid());
        for (var fluid : recipe.getFluidOutputs()) {
            fluidsOut.add(FluidTanks.of(fluid));
            fluidOutStacks.add(FluidTanks.stack(fluid));
        }
        List<EmiStack> items = new ArrayList<>();
        for (StackWithChance entry : recipe.getItemOutput()) {
            ItemStack stack = entry.stack().get();
            if (!stack.isEmpty()) {
                // EMI styles chance slots itself; the host prints the odds in a tooltip callback.
                items.add(EmiStack.of(stack).setChance(entry.chance()));
            }
        }
        this.itemsOut = items.isEmpty() ? EmiStack.EMPTY : EmiIngredient.of(items);
        this.itemStacks = items;
        this.time = recipe.getTotalProcessTime();
        this.energyPerTick = this.time <= 0 ? 0 : recipe.getTotalProcessEnergy() / this.time;

        inputs.add(input);
        outputs.addAll(fluidOutStacks);
        if (!itemsOut.isEmpty()) {
            outputs.addAll(items);
        }
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addTexture(DistillationCategory.TEXTURE, 0, 0, DistillationCategory.WIDTH, DistillationCategory.HEIGHT,
                0, 0);
        // TankWidget insets its own bounds by a pixel on every side, so the widget is the art's fluid area grown by 1.
        FluidTanks.addExact(widgets, input, IN_X - 1, IN_Y - 1, IN_WIDTH + 2, IN_HEIGHT + 2, capacity(input));
        long total = 0;
        for (EmiIngredient fluid : fluidsOut) {
            total += fluid.getAmount();
        }
        long filled = 0;
        int bottom = OUT_BOTTOM;
        for (int i = fluidsOut.size() - 1; i >= 0; i--) {
            EmiIngredient fluid = fluidsOut.get(i);
            filled += fluid.getAmount();
            int top = Math.min(bottom - 1, OUT_BOTTOM - (int) (OUT_HEIGHT * filled / Math.max(1, total)));
            FluidTanks.addExact(widgets, fluid, OUT_X - 1, top - 1, OUT_WIDTH + 2, bottom - top + 2, capacity(fluid))
                    .recipeContext(this);
            bottom = top;
        }
        if (itemsOut.isEmpty()) {
            RecipeSlots.addEmpty(widgets, ITEM_X, ITEM_Y);
        } else {
            RecipeSlots.addFramed(widgets, itemsOut, ITEM_X, ITEM_Y).recipeContext(this);
        }
        // The host shifts this block 23px right, clear of the input tank that runs down the left edge.
        IpText.addLines(widgets, IeText.energyPerTick(energyPerTick), IeText.seconds(time),
                DistillationCategory.WIDTH, DistillationCategory.HEIGHT, 23);
    }

    private static int capacity(EmiIngredient fluid) {
        return (int) Math.min(Integer.MAX_VALUE, fluid.getAmount());
    }
}

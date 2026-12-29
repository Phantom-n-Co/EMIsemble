package dev.wp.emisemble.compat.malum.spirit_repair;

import com.sammy.malum.common.recipe.spirit_repair.SpiritRepairRecipe;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ListEmiIngredient;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.utils.AlphaTextures;
import dev.wp.emisemble.utils.OwnFrameRecipe;
import dev.wp.emisemble.utils.RecipeSlots;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The spirit row across the top, the repair material beside the damaged item, the repaired item below. */
final class SpiritRepairEmiRecipe extends BasicEmiRecipe implements OwnFrameRecipe {
    private static final int SPIRIT_X = 56;
    private static final int SPIRIT_Y = 8;
    private static final int MATERIAL_X = 39;
    private static final int MATERIAL_Y = 53;
    private static final int DAMAGED_X = 77;
    private static final int DAMAGED_Y = 53;
    private static final int REPAIRED_X = 58;
    private static final int REPAIRED_Y = 120;

    private final RecipeHolder<SpiritRepairRecipe> holder;
    private final List<EmiStack> spirits;
    private final EmiIngredient material;
    private final EmiIngredient damaged;
    private final EmiIngredient repaired;

    SpiritRepairEmiRecipe(RecipeHolder<SpiritRepairRecipe> holder, List<EmiStack> damagedStacks,
                          List<EmiStack> repairedStacks) {
        super(SpiritRepairCompat.CATEGORY, holder.id(), SpiritRepairCompat.WIDTH, SpiritRepairCompat.HEIGHT);
        SpiritRepairRecipe recipe = holder.value();
        this.holder = holder;
        // asItemStack carries the spirit's own shard count, which is what the host's slot shows.
        this.spirits = recipe.spirits.stream().map(spirit -> EmiStack.of(spirit.asItemStack())).toList();
        this.material = collapsed(stacks(List.of(recipe.repairMaterial.getItems())), recipe.repairMaterial.count());
        // Damaged and repaired are stacks carrying a Damage component, and a tag-shaped ingredient would put the
        // pristine item in the slot instead — the wear is the whole point of the page.
        this.damaged = collapsed(damagedStacks, 1);
        this.repaired = collapsed(repairedStacks, 1);

        inputs.add(damaged);
        inputs.addAll(spirits);
        inputs.add(material);
        outputs.addAll(repairedStacks);
    }

    @Nullable
    static SpiritRepairEmiRecipe of(RecipeHolder<SpiritRepairRecipe> holder, RepairedImpetus impetus) {
        List<ItemStack> before = holder.value().getDamagedItems();
        List<ItemStack> after = holder.value().getRepairedItems();
        List<EmiStack> damaged = new ArrayList<>();
        List<EmiStack> repaired = new ArrayList<>();
        for (int i = 0; i < before.size(); i++) {
            ItemStack broken = before.get(i);
            Item whole = impetus.of(broken.getItem());
            ItemStack result = whole == null ? after.get(i) : whole.getDefaultInstance();
            if (ItemStack.matches(broken, result)) {
                continue;
            }
            damaged.add(EmiStack.of(broken.isDamageableItem() ? broken : broken.getItem().getDefaultInstance()));
            repaired.add(EmiStack.of(result));
        }
        return damaged.isEmpty() ? null : new SpiritRepairEmiRecipe(holder, damaged, repaired);
    }

    private static List<EmiStack> stacks(List<ItemStack> stacks) {
        return stacks.stream().map(EmiStack::of).toList();
    }

    /** One stack reads better as the stack itself; a longer list has to cycle through them. */
    private static EmiIngredient collapsed(List<EmiStack> stacks, long amount) {
        return stacks.size() == 1 ? stacks.getFirst() : new ListEmiIngredient(stacks, amount);
    }

    @Override
    public RecipeHolder<?> getBackingRecipe() {
        return holder;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        AlphaTextures.add(widgets, SpiritRepairCompat.TEXTURE, SpiritRepairCompat.SHEET,
                -4, -4, SpiritRepairCompat.WIDTH + 8, SpiritRepairCompat.HEIGHT + 8, 1, 0);
        if (!spirits.isEmpty()) {
            sockets(widgets, spirits.size());
            int left = leftOfRow(spirits.size());
            for (int i = 0; i < spirits.size(); i++) {
                RecipeSlots.add(widgets, spirits.get(i), left + 18 * i, SPIRIT_Y);
            }
        }
        RecipeSlots.add(widgets, material, MATERIAL_X, MATERIAL_Y);
        RecipeSlots.add(widgets, damaged, DAMAGED_X, DAMAGED_Y);
        RecipeSlots.add(widgets, repaired, REPAIRED_X, REPAIRED_Y).recipeContext(this);
    }

    private static int leftOfRow(int slots) {
        return SPIRIT_X - 9 * (slots - 1);
    }

    // The host draws the codex socket sheet behind the spirit row because the page art has no frames there.
    private static void sockets(WidgetHolder widgets, int slots) {
        int left = leftOfRow(slots);
        for (int i = 0; i < slots; i++) {
            AlphaTextures.add(widgets, SpiritRepairCompat.SOCKETS, SpiritRepairCompat.SOCKET_SHEET,
                    left - 1 + 18 * i, SPIRIT_Y - 3, 18, 22, 2, 0);
        }
        AlphaTextures.add(widgets, SpiritRepairCompat.SOCKETS, SpiritRepairCompat.SOCKET_SHEET,
                left - 3, SPIRIT_Y - 3, 2, 22, 0, 0);
        AlphaTextures.add(widgets, SpiritRepairCompat.SOCKETS, SpiritRepairCompat.SOCKET_SHEET,
                left - 1 + 18 * slots, SPIRIT_Y - 3, 2, 22, 20, 0);
    }
}

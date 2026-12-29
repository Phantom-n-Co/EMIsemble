package dev.wp.emisemble.compat.thaumaturge.vanilla;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.recipe.SalisMundusRecipe;
import com.leclowndu93150.thaumaturge.content.taint.item.EssentiaCrystalFactory;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.Emisemble;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Salis mundus on EMI's vanilla crafting category: EMI drops every CustomRecipe, so the page has to be rebuilt. */
public final class SalisMundusPage {
    private static final int CRYSTAL_SLOTS = 3;

    private SalisMundusPage() {}

    public static void register(EmiRegistry registry) {
        List<RecipeHolder<CraftingRecipe>> recipes;
        try {
            recipes = registry.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        } catch (Throwable t) {
            Emisemble.LOGGER.warn("thaumaturge: could not read the crafting recipes for the salis mundus page", t);
            return;
        }

        int added = 0;
        for (RecipeHolder<CraftingRecipe> holder : recipes) {
            if (!(holder.value() instanceof SalisMundusRecipe)) {
                continue;
            }
            try {
                registry.addRecipe(new Page(idOf(holder)));
                added++;
            } catch (Throwable t) {
                Emisemble.LOGGER.warn("Skipping the salis mundus page for {}", holder.id(), t);
            }
        }
        if (added == 0) {
            Emisemble.LOGGER.warn("thaumaturge: no salis mundus recipe found, the crafting page is missing");
        } else {
            Emisemble.LOGGER.info("thaumaturge: {} salis mundus crafting pages registered", added);
        }
    }

    private static List<EmiIngredient> inputs() {
        List<EmiIngredient> inputs = new ArrayList<>(3 + CRYSTAL_SLOTS);
        inputs.add(EmiStack.of(Items.FLINT));
        inputs.add(EmiStack.of(Items.BOWL));
        inputs.add(EmiStack.of(Items.REDSTONE));

        List<EmiStack> crystals = crystalStacks();
        for (int slot = 0; slot < CRYSTAL_SLOTS; slot++) {
            inputs.add(EmiIngredient.of(crystals.size() < CRYSTAL_SLOTS ? crystals : everyThird(crystals, slot)));
        }
        return inputs;
    }

    private static List<EmiStack> crystalStacks() {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            List<ItemStack> variants = EssentiaCrystalFactory.discoveredCrystals(player);
            if (!variants.isEmpty()) {
                return variants.stream()
                        .sorted(Comparator.comparingInt((ItemStack crystal) -> held(player, crystal)).reversed())
                        .map(EmiStack::of).toList();
            }
        }
        return List.of(EmiStack.of(TTItems.ESSENTIA_CRYSTAL.get()));
    }

    private static List<EmiIngredient> everyCrystal() {
        Level level = Minecraft.getInstance().level;
        return level == null ? List.of() : level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).listElements()
                .<EmiIngredient>map(aspect -> EmiStack.of(EssentiaCrystalFactory.of(aspect))).toList();
    }

    private static List<EmiStack> everyThird(List<EmiStack> stacks, int offset) {
        List<EmiStack> third = new ArrayList<>();
        for (int i = offset; i < stacks.size(); i += CRYSTAL_SLOTS) {
            third.add(stacks.get(i));
        }
        return third;
    }

    private static int held(Player player, ItemStack crystal) {
        int count = 0;
        for (Slot slot : player.containerMenu.slots) {
            if (ItemStack.isSameItemSameComponents(slot.getItem(), crystal)) {
                count += slot.getItem().getCount();
            }
        }
        return count;
    }

    // Synthetic: removing the custom recipe by id would also delete the replacement, EMI applies that at bake time.
    private static ResourceLocation idOf(RecipeHolder<CraftingRecipe> holder) {
        return ResourceLocation.fromNamespaceAndPath("thaumaturge",
                "/salis_mundus/" + holder.id().getNamespace() + "/" + holder.id().getPath());
    }

    private static final class Page extends EmiCraftingRecipe {
        private final List<EmiIngredient> crystals = everyCrystal();

        private Page(ResourceLocation id) {
            super(inputs(), EmiStack.of(TTItems.SALIS_MUNDUS.get()), id, false);
        }

        @Override
        public List<EmiIngredient> getInputs() {
            return inputs();
        }

        @Override
        public List<EmiIngredient> getCatalysts() {
            return crystals;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            List<EmiIngredient> inputs = inputs();
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 60, 18);
            for (int i = 0; i < 9; i++) {
                widgets.addSlot(i < inputs.size() ? inputs.get(i) : EmiStack.EMPTY, i % 3 * 18, i / 3 * 18);
            }
            widgets.addSlot(output, 92, 14).large(true).recipeContext(this);
        }
    }
}

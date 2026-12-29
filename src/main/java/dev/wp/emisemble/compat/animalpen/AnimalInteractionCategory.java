package dev.wp.emisemble.compat.animalpen;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.Emisemble;
import dev.wp.emisemble.network.AnimalPenPayload;
import dev.wp.emisemble.utils.EmiRecipes;
import dev.wp.emisemble.utils.EntityPreview;
import dev.wp.emisemble.utils.RecipeSlots;
import dev.wp.emisemble.utils.TranslatedCategory;
import lv.id.bonne.animalpen.registries.AnimalPenBlockRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.WoodType;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Animal Pens as a recipe viewer: one page per animal, a live render of it and one labelled row per interaction. */
public final class AnimalInteractionCategory {
    public static final EmiRecipeCategory CATEGORY = new TranslatedCategory(
            ResourceLocation.fromNamespaceAndPath(Emisemble.MOD_ID, "animal_interactions"),
            EmiStack.of(pen()), "emisemble.category.animal_pen_interactions");

    private AnimalInteractionCategory() {}

    static int register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, blocks(AnimalPenBlockRegistry.ANIMAL_PENS.values().stream()));
        registry.addWorkstation(CATEGORY, blocks(Stream.of(AnimalPenBlockRegistry.AQUARIUM)));
        registry.addWorkstation(CATEGORY, blocks(Stream.of(
                Stream.of(AnimalPenBlockRegistry.AVIARY, AnimalPenBlockRegistry.GOLD_AVIARY),
                AnimalPenBlockRegistry.COPPER_AVIARIES.values().stream(),
                AnimalPenBlockRegistry.WAXED_COPPER_AVIARIES.values().stream()).flatMap(Function.identity())));

        int added = 0;
        for (AnimalPenPayload.Page view : AnimalPenData.pages()) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(view.entity())) {
                continue;
            }
            try {
                if (EmiRecipes.add(registry, new Page(view))) {
                    added++;
                }
            } catch (Throwable t) {
                Emisemble.LOGGER.warn("animal_pen: skipping interaction page {}", view.id(), t);
            }
        }
        return added;
    }

    private static EmiIngredient blocks(Stream<? extends Supplier<Block>> blocks) {
        return EmiIngredient.of(blocks.map(block -> EmiStack.of(block.get()))
                .sorted(Comparator.comparing(stack -> stack.getId().toString())).toList());
    }

    private static Item pen() {
        var oak = AnimalPenBlockRegistry.ANIMAL_PENS.get(WoodType.OAK);
        if (oak != null) {
            return oak.get().asItem();
        }
        return AnimalPenBlockRegistry.ANIMAL_PENS.values().stream().findFirst()
                .map(holder -> holder.get().asItem()).orElse(Items.AIR);
    }

    private static final class Page extends BasicEmiRecipe {
        private static final int WIDTH = 170;
        private static final int ROW_Y0 = 4;
        private static final int ROW_PITCH = 20;
        private static final int PREVIEW_X = 2;
        private static final int PREVIEW_Y = 2;
        private static final int PREVIEW_W = 40;
        private static final int PREVIEW_H = 46;
        private static final int LABEL_X = 46;
        private static final int LABEL_COLOR = 0xFF404040;
        private static final int INPUT_JEI_X = 103;
        private static final int ARROW_X = 122;
        private static final int RESULT_JEI_X = 149;

        private final AnimalPenPayload.Page view;
        private LivingEntity preview;

        private Page(AnimalPenPayload.Page view) {
            super(CATEGORY, view.id(), WIDTH, height(view.rows().size()));
            this.view = view;

            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(view.entity());
            SpawnEggItem egg = type == null ? null : SpawnEggItem.byId(type);
            if (egg != null) {
                inputs.add(EmiStack.of(egg));
            }
            for (AnimalPenPayload.Row row : view.rows()) {
                for (ItemStack stack : row.inputs()) {
                    inputs.add(EmiStack.of(stack));
                }
                for (ItemStack stack : row.results()) {
                    addOutput(EmiStack.of(stack));
                }
            }
            if (outputs.isEmpty() && egg != null) {
                outputs.add(EmiStack.of(egg));
            }
        }

        private static int height(int rows) {
            return Math.max(50, 6 + rows * ROW_PITCH);
        }

        private void addOutput(EmiStack stack) {
            for (EmiStack other : outputs) {
                if (other.isEqual(stack)) {
                    return;
                }
            }
            outputs.add(stack);
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            int previewY = (getDisplayHeight() - PREVIEW_H) / 2;
            widgets.addDrawable(PREVIEW_X, previewY, PREVIEW_W, PREVIEW_H, (draw, mouseX, mouseY, delta) ->
                    EntityPreview.draw(draw, view.entity(), preview(), mouseX - PREVIEW_X, mouseY - previewY,
                            PREVIEW_W, PREVIEW_H));
            widgets.addTooltip((mouseX, mouseY) -> EntityPreview.tooltip(view.entity()),
                    PREVIEW_X, previewY, PREVIEW_W, PREVIEW_H);

            List<AnimalPenPayload.Row> rows = view.rows();
            for (int i = 0; i < rows.size(); i++) {
                AnimalPenPayload.Row row = rows.get(i);
                int slotY = ROW_Y0 + i * ROW_PITCH;
                widgets.addText(Component.translatable(row.label()), LABEL_X, slotY + 5, LABEL_COLOR, false);
                slot(widgets, row.inputs(), INPUT_JEI_X, slotY + 1);
                if (!row.results().isEmpty()) {
                    widgets.addTexture(EmiTexture.EMPTY_ARROW, ARROW_X, slotY + 1);
                    slot(widgets, row.results(), RESULT_JEI_X, slotY + 1).recipeContext(this);
                }
            }
        }

        // The whole family in one slot: EMI's tag/list badge and its all-items tooltip, never a name list on the page.
        private static SlotWidget slot(WidgetHolder widgets, List<ItemStack> stacks, int jeiX, int jeiY) {
            List<EmiStack> list = stacks.stream().map(EmiStack::of).toList();
            EmiIngredient ingredient = EmiIngredient.of(list);
            return RecipeSlots.addFramed(widgets, ingredient, jeiX, jeiY);
        }

        private LivingEntity preview() {
            if (this.preview == null) {
                this.preview = EntityPreview.create(view.entity(), null);
            }
            return this.preview;
        }

        @Override
        public boolean supportsRecipeTree() {
            return false;
        }
    }
}

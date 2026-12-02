package dev.wp.emisemble.compat.malum.spirit_drops;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.Emisemble;
import dev.wp.emisemble.porting.EntityPreview;
import dev.wp.emisemble.porting.RecipeSlots;
import dev.wp.emisemble.porting.TranslatedCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Spirit drops: the entries Malum's reload listener holds on an integrated server, or the copy a server running this
 * mod sends on join. A server without the mod leaves the category empty, as JEI's own plugins do.
 */
public final class SpiritDropsCompat {
    /** Own namespace: the page is ours, built from Malum's data, and owes nothing to a JEI-only addon's ids. */
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("emisemble", "spirit_drops");

    public static final EmiRecipeCategory CATEGORY = new TranslatedCategory(ID,
            EmiStack.of(BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("malum", "arcane_spirit"))
                    .map(ItemStack::new).orElse(ItemStack.EMPTY)),
            "emisemble.category.spirit_drops");

    private SpiritDropsCompat() {}

    public static int register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        int added = 0;
        try {
            List<Map.Entry<ResourceLocation, List<ItemStack>>> entries =
                    new ArrayList<>(SpiritDropsData.drops().entrySet());
            entries.sort(Comparator.comparing(e -> e.getKey().toString()));
            for (Map.Entry<ResourceLocation, List<ItemStack>> entry : entries) {
                if (!BuiltInRegistries.ENTITY_TYPE.containsKey(entry.getKey())) {
                    continue;
                }
                try {
                    registry.addRecipe(new Page(entry.getKey(), entry.getValue()));
                    added++;
                } catch (Throwable t) {
                    Emisemble.LOGGER.warn("Skipping spirit drop page for {}", entry.getKey(), t);
                }
            }
            if (entries.isEmpty()) {
                Emisemble.LOGGER.warn("malum: no spirit drop data; a remote server needs this mod to send it");
            }
        } catch (Throwable t) {
            Emisemble.LOGGER.warn("malum: spirit drop data unavailable", t);
        }
        Emisemble.LOGGER.info("malum: {} spirit drop recipes registered", added);
        return added;
    }

    private static final class Page extends BasicEmiRecipe {
        private static final int WIDTH = 132;
        private static final int HEIGHT = 54;
        private static final int COLUMNS = 4;
        private static final int SLOT = 18;
        private static final Map<EntityType<?>, LivingEntity> CACHE = new WeakHashMap<>();

        private final ResourceLocation entityId;
        private final ItemStack egg;

        Page(ResourceLocation entityId, List<ItemStack> drops) {
            super(CATEGORY, ResourceLocation.fromNamespaceAndPath(ID.getNamespace(),
                    "/" + entityId.toLanguageKey()), WIDTH, HEIGHT);
            this.entityId = entityId;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entityId);
            SpawnEggItem spawnEgg = type == null ? null : SpawnEggItem.byId(type);
            this.egg = spawnEgg == null ? ItemStack.EMPTY : new ItemStack(spawnEgg);
            // Not drawn, exactly as the host does it: the egg only makes the page findable from an item search.
            if (!egg.isEmpty()) {
                inputs.add(EmiStack.of(egg));
            }
            List<EmiStack> stacks = drops.stream().map(EmiStack::of).toList();
            inputs.addAll(stacks);
            outputs.addAll(stacks);
        }

        // The drops are both inputs and outputs, and the egg is a lookup key, so there is nothing to root a tree in.
        @Override
        public boolean supportsRecipeTree() {
            return false;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            List<ItemStack> drops = getOutputs().stream().map(EmiStack::getItemStack).toList();
            int cols = Math.min(drops.size(), COLUMNS);
            int rows = Math.max(1, (drops.size() + COLUMNS - 1) / COLUMNS);
            int startX = 88 - cols * SLOT / 2;
            int startY = (HEIGHT - rows * SLOT) / 2;
            // The drop cells are the page's outputs, so they carry the context: a lookup on a spirit opens the page.
            for (int i = 0; i < drops.size(); i++) {
                RecipeSlots.addFramed(widgets, EmiStack.of(drops.get(i)), startX + (i % COLUMNS) * SLOT,
                        startY + (i / COLUMNS) * SLOT).recipeContext(this);
            }
            widgets.addDrawable(3, 2, 40, 50, (draw, mouseX, mouseY, delta) ->
                    EntityPreview.draw(draw, entityId, preview(), mouseX, mouseY, 3, 2, 40, 50));
            widgets.addTooltip((mouseX, mouseY) -> EntityPreview.tooltip(entityId), 3, 2, 40, 50);
        }

        private LivingEntity preview() {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entityId);
            Minecraft client = Minecraft.getInstance();
            if (type == null || client.level == null) {
                return null;
            }
            try {
                return CACHE.computeIfAbsent(type, t -> t.create(client.level) instanceof LivingEntity living ? living : null);
            } catch (Throwable t) {
                return null;
            }
        }
    }
}

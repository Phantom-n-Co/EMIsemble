package dev.wp.emisemble.compat.animalpen;

import dev.wp.emisemble.network.AnimalPenPayload;
import lv.id.bonne.animalpen.interaction.ingredient.CustomIngredient;
import lv.id.bonne.animalpen.interaction.model.AnimalInteraction;
import lv.id.bonne.animalpen.interaction.textentry.TextEntry;
import lv.id.bonne.animalpen.interaction.textentry.TextEntryVisibility;
import lv.id.bonne.animalpen.processing.function.core.BucketablePickup;
import lv.id.bonne.animalpen.registries.AnimalPenInteractionRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The interaction table is server data: an integrated server reads the host's registry, a remote one gets the pages
 * this mod sends. The payload wins because the host's own join burst can leave the client registry half-filled. */
public final class AnimalPenData {
    private static final String LABEL = "emisemble.animal_pen.interaction.";

    private static volatile List<AnimalPenPayload.Page> synced = List.of();

    private AnimalPenData() {}

    public static List<AnimalPenPayload.Page> pages() {
        List<AnimalPenPayload.Page> sent = synced;
        if (!sent.isEmpty()) {
            return sent;
        }
        try {
            List<AnimalPenPayload.Page> pages = new ArrayList<>();
            List<Map.Entry<ResourceKey<EntityType<?>>, List<AnimalInteraction>>> all =
                    new ArrayList<>(AnimalPenInteractionRegistry.getAll().entrySet());
            all.sort(Comparator.comparing(entry -> entry.getKey().location().toString()));
            for (Map.Entry<ResourceKey<EntityType<?>>, List<AnimalInteraction>> entry : all) {
                pages.addAll(pages(entry.getKey().location(), entry.getValue()));
            }
            return List.copyOf(pages);
        } catch (Throwable t) {
            return List.of();
        }
    }

    /** One page per animal; each interaction with an item and a ready line becomes one row, grouped by its input. */
    public static List<AnimalPenPayload.Page> pages(ResourceLocation entity, List<AnimalInteraction> interactions) {
        Map<List<String>, Group> groups = new LinkedHashMap<>();
        for (AnimalInteraction interaction : interactions) {
            ItemStack[] items = interaction.ingredient().getItems();
            if (items.length == 0) {
                continue;
            }
            TextEntry ready = ready(interaction);
            if (ready == null) {
                continue;
            }
            List<ItemStack> inputs = distinct(List.of(items));
            Group group = groups.computeIfAbsent(signature(inputs),
                    key -> new Group(LABEL + interaction.id(), inputs));
            if (yields(interaction)) {
                group.add(ready.resultItem());
            }
        }
        List<AnimalPenPayload.Row> rows = new ArrayList<>(groups.size());
        for (Group group : groups.values()) {
            rows.add(group.build());
        }
        if (rows.isEmpty()) {
            return List.of();
        }
        return List.of(new AnimalPenPayload.Page(
                ResourceLocation.fromNamespaceAndPath("animal_pen", "/interactions/" + entity.getNamespace() + "/" + entity.getPath()),
                entity, rows));
    }

    public static void accept(AnimalPenPayload payload) {
        synced = payload.pages();
    }

    public static void clear() {
        synced = List.of();
    }

    private static boolean yields(AnimalInteraction interaction) {
        return interaction.lootEntry() != null || interaction.runFunctions().stream()
                .anyMatch(function -> function.id().function() instanceof BucketablePickup);
    }

    private static TextEntry ready(AnimalInteraction interaction) {
        for (TextEntry line : interaction.textLines()) {
            if (line.visibility() == TextEntryVisibility.READY) {
                return line;
            }
        }
        return null;
    }

    // An explicit item and the same item through a tag arrive twice; the row only needs it once.
    private static List<ItemStack> distinct(List<ItemStack> stacks) {
        List<ItemStack> distinct = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty() && !contains(distinct, stack)) {
                distinct.add(stack);
            }
        }
        return List.copyOf(distinct);
    }

    // Tag order decides the resolved array, so the key sorts it: identical inputs group whichever tag produced them.
    private static List<String> signature(List<ItemStack> stacks) {
        return stacks.stream()
                .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()) + "|" + stack.getComponentsPatch())
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private static boolean contains(List<ItemStack> stacks, ItemStack stack) {
        for (ItemStack other : stacks) {
            if (ItemStack.isSameItemSameComponents(other, stack)) {
                return true;
            }
        }
        return false;
    }

    private static final class Group {
        private final String label;
        private final List<ItemStack> inputs;
        private final List<ItemStack> results = new ArrayList<>();

        private Group(String label, List<ItemStack> inputs) {
            this.label = label;
            this.inputs = inputs;
        }

        // A result that is the input itself describes a feed, and a feed yields no item.
        private void add(CustomIngredient resultItem) {
            for (ItemStack stack : resultItem.getItems()) {
                if (stack.isEmpty() || contains(this.inputs, stack) || contains(this.results, stack)) {
                    continue;
                }
                this.results.add(stack);
            }
        }

        private AnimalPenPayload.Row build() {
            return new AnimalPenPayload.Row(this.label, this.inputs, this.results);
        }
    }
}

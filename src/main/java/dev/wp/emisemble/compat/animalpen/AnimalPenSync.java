package dev.wp.emisemble.compat.animalpen;

import dev.wp.emisemble.Emisemble;
import dev.wp.emisemble.network.AnimalPenPayload;
import dev.wp.emisemble.network.Payloads;
import lv.id.bonne.animalpen.interaction.model.AnimalInteraction;
import lv.id.bonne.animalpen.registries.AnimalPenInteractionRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Server side of the animal interaction sync: the pages go out on join and on every data pack reload. */
public final class AnimalPenSync {
    private AnimalPenSync() {}

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        // Checked before any Animal Pen type is touched, so a server without the host never loads one.
        if (!Emisemble.isAvailable("animal_pen")) {
            return;
        }
        AnimalPenPayload payload = payload();
        if (payload.pages().isEmpty()) {
            return;
        }
        Emisemble.LOGGER.info("animal_pen: syncing {} interaction pages", payload.pages().size());
        Payloads.sync(event, payload);
    }

    private static AnimalPenPayload payload() {
        List<AnimalPenPayload.Page> pages = new ArrayList<>();
        List<Map.Entry<ResourceKey<EntityType<?>>, List<AnimalInteraction>>> all =
                new ArrayList<>(AnimalPenInteractionRegistry.getAll().entrySet());
        all.sort(Comparator.comparing(entry -> entry.getKey().location().toString()));
        for (Map.Entry<ResourceKey<EntityType<?>>, List<AnimalInteraction>> entry : all) {
            try {
                pages.addAll(AnimalPenData.pages(entry.getKey().location(), entry.getValue()));
            } catch (Throwable t) {
                Emisemble.LOGGER.warn("animal_pen: could not build pages for {}",
                        entry.getKey().location(), t);
            }
        }
        return new AnimalPenPayload(pages);
    }
}

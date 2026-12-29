package dev.wp.emisemble.compat.malum.spirit_repair;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sammy.malum.registry.common.MalumDataMaps;
import dev.wp.emisemble.Emisemble;
import dev.wp.emisemble.network.Payloads;
import dev.wp.emisemble.network.RepairedImpetusPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class RepairedImpetus {
    @Nullable
    private static volatile Map<Item, Item> synced;

    private final Map<Item, Item> table = table();

    RepairedImpetus() {}

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (Emisemble.isAvailable("malum")) {
            Payloads.sync(event, new RepairedImpetusPayload(loaded()));
        }
    }

    public static void accept(RepairedImpetusPayload payload) {
        synced = payload.repaired();
    }

    public static void clear() {
        synced = null;
    }

    @Nullable
    Item of(Item broken) {
        return table.get(broken);
    }

    private static Map<Item, Item> table() {
        Map<Item, Item> sent = synced;
        if (sent != null) {
            return sent;
        }
        return Minecraft.getInstance().hasSingleplayerServer() ? loaded() : shipped();
    }

    private static Map<Item, Item> loaded() {
        Map<Item, Item> table = new HashMap<>();
        BuiltInRegistries.ITEM.getDataMap(MalumDataMaps.REPAIRED_IMPETUS_VARIANT).forEach((broken, data) ->
                table.put(BuiltInRegistries.ITEM.get(broken), data.otherImpetus().value()));
        return table;
    }

    private static Map<Item, Item> shipped() {
        Map<Item, Item> table = new HashMap<>();
        for (IModFileInfo mod : ModList.get().getModFiles()) {
            Path file = mod.getFile().findResource("data", "malum", "data_maps", "item", "repaired_impetus_variant.json");
            if (!Files.exists(file)) {
                continue;
            }
            try (Reader reader = Files.newBufferedReader(file)) {
                JsonObject values = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("values");
                for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
                    String repaired = entry.getValue().getAsJsonObject().get("other_impetus").getAsString();
                    table.put(item(entry.getKey()), item(repaired));
                }
            } catch (Exception e) {
                Emisemble.LOGGER.warn("malum: could not read the repaired impetus table {}", file, e);
            }
        }
        return table;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }
}

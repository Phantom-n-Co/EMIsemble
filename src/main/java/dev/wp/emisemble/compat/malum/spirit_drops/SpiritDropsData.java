package dev.wp.emisemble.compat.malum.spirit_drops;

import com.sammy.malum.core.listeners.SpiritDataReloadListener;
import com.sammy.malum.core.systems.spirit.EntitySpiritDropData;
import dev.wp.emisemble.network.SpiritDropsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Malum fills its spirit data on the server only: what the server sent wins, its own map counts in single player. */
public final class SpiritDropsData {
    @Nullable
    private static volatile Map<ResourceLocation, List<ItemStack>> synced;

    private SpiritDropsData() {}

    public static Map<ResourceLocation, List<ItemStack>> drops() {
        Map<ResourceLocation, List<ItemStack>> sent = synced;
        if (sent != null) {
            return sent;
        }
        Map<ResourceLocation, List<ItemStack>> local = new LinkedHashMap<>();
        if (!Minecraft.getInstance().hasSingleplayerServer()) {
            return local;
        }
        for (Map.Entry<ResourceLocation, EntitySpiritDropData> entry : SpiritDataReloadListener.SPIRIT_DATA.entrySet()) {
            List<ItemStack> stacks = SpiritDropsSync.drops(entry.getValue());
            if (!stacks.isEmpty()) {
                local.put(entry.getKey(), stacks);
            }
        }
        return local;
    }

    public static void accept(SpiritDropsPayload payload) {
        Map<ResourceLocation, List<ItemStack>> sent = new LinkedHashMap<>();
        for (SpiritDropsPayload.Entry entry : payload.entries()) {
            sent.put(entry.entity(), List.copyOf(entry.drops()));
        }
        synced = sent;
    }

    public static void clear() {
        synced = null;
    }
}

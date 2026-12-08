package dev.wp.emisemble.compat.neovitae;

import com.breakinblocks.neovitae.client.screen.RoutingNodeScreen;
import com.breakinblocks.neovitae.common.blockentity.routing.FilteredRoutingNodeBlockEntity;
import com.breakinblocks.neovitae.common.menu.NVMenus;
import com.breakinblocks.neovitae.common.menu.RoutingNodeMenu;
import com.breakinblocks.neovitae.common.network.RoutingNodeSetAmountPayload;
import com.breakinblocks.neovitae.common.network.RoutingNodeSetComponentsPayload;
import com.breakinblocks.neovitae.common.network.RoutingNodeSetFluidGhostPayload;
import com.breakinblocks.neovitae.common.network.RoutingNodeSetGhostPayload;
import com.breakinblocks.neovitae.common.routing.FilterMatchRules;
import com.breakinblocks.neovitae.common.routing.SideFilterConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.serializer.EmiIngredientSerializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class NeoVitaeCompat {

    private static final String ITEM_TAG_PREFIX = "#item:";
    private static final int MAX_ITEM_AMOUNT = 999_999;
    private static final int MAX_FLUID_AMOUNT = 1_000_000_000;

    public record ItemEntry(ItemStack stack, @Nullable ResourceLocation tagRule, int amount) {

        boolean sameKey(ItemEntry other) {
            return tagRule != null ? tagRule.equals(other.tagRule)
                    : other.tagRule == null && ItemStack.isSameItemSameComponents(stack, other.stack);
        }

        ItemEntry plus(int more) {
            return new ItemEntry(stack, tagRule, clamp(amount, more, MAX_ITEM_AMOUNT));
        }
    }

    public record FluidEntry(FluidStack stack, int amount) {

        boolean sameKey(FluidEntry other) {
            return FluidStack.isSameFluidSameComponents(stack, other.stack);
        }

        FluidEntry plus(int more) {
            return new FluidEntry(stack, clamp(amount, more, MAX_FLUID_AMOUNT));
        }
    }

    public record Entries(List<ItemEntry> items, List<FluidEntry> fluids) {

        public boolean isEmpty() {
            return items.isEmpty() && fluids.isEmpty();
        }
    }

    private NeoVitaeCompat() {
    }

    public static void register(EmiRegistry registry) {
        RoutingNodeHandler handler = new RoutingNodeHandler();
        registry.addDragDropHandler(RoutingNodeScreen.class, handler);
        registry.addRecipeHandler(NVMenus.ROUTING_NODE.get(), handler);
    }

    public static Entries collect(List<? extends EmiIngredient> ingredients) {
        List<ItemEntry> items = new ArrayList<>();
        List<FluidEntry> fluids = new ArrayList<>();
        for (EmiIngredient ingredient : ingredients) {
            if (ingredient.isEmpty()) {
                continue;
            }
            long total = ingredient.getAmount();
            ResourceLocation tagId = itemTagId(ingredient);
            if (tagId != null) {
                ItemStack representative = firstItem(ingredient);
                if (!representative.isEmpty()) {
                    mergeItem(items, new ItemEntry(representative,
                            FilterMatchRules.tagRule(TagKey.create(Registries.ITEM, tagId)),
                            clamp(0, total, MAX_ITEM_AMOUNT)));
                    continue;
                }
            }
            for (EmiStack stack : ingredient.getEmiStacks()) {
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack item = stack.getItemStack();
                if (!item.isEmpty()) {
                    mergeItem(items, new ItemEntry(item.copyWithCount(1), null, clamp(0, total, MAX_ITEM_AMOUNT)));
                    continue;
                }
                Fluid fluid = stack.getKeyOfType(Fluid.class);
                if (fluid != null) {
                    mergeFluid(fluids, new FluidEntry(
                            new FluidStack(BuiltInRegistries.FLUID.wrapAsHolder(fluid), 1, stack.getComponentChanges()),
                            clamp(0, total, MAX_FLUID_AMOUNT)));
                }
            }
        }
        return new Entries(items, fluids);
    }

    @Nullable
    private static ResourceLocation itemTagId(EmiIngredient ingredient) {
        JsonElement json = EmiIngredientSerializer.getSerialized(ingredient);
        if (json == null) {
            return null;
        }
        if (json.isJsonPrimitive()) {
            String value = json.getAsString();
            return value.startsWith(ITEM_TAG_PREFIX) ? ResourceLocation.tryParse(value.substring(ITEM_TAG_PREFIX.length())) : null;
        }
        if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (object.has("type") && "tag".equals(object.get("type").getAsString())
                    && object.has("registry") && "minecraft:item".equals(object.get("registry").getAsString())
                    && object.has("id")) {
                return ResourceLocation.tryParse(object.get("id").getAsString());
            }
        }
        return null;
    }

    private static void mergeItem(List<ItemEntry> list, ItemEntry entry) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).sameKey(entry)) {
                list.set(i, list.get(i).plus(entry.amount()));
                return;
            }
        }
        list.add(entry);
    }

    private static void mergeFluid(List<FluidEntry> list, FluidEntry entry) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).sameKey(entry)) {
                list.set(i, list.get(i).plus(entry.amount()));
                return;
            }
        }
        list.add(entry);
    }

    private static int clamp(long base, long more, int max) {
        return (int) Math.max(0, Math.min(max, base + more));
    }

    private static ItemStack firstItem(EmiIngredient ingredient) {
        for (EmiStack stack : ingredient.getEmiStacks()) {
            ItemStack item = stack.getItemStack();
            if (!item.isEmpty()) {
                return item.copyWithCount(1);
            }
        }
        return ItemStack.EMPTY;
    }

    public static void add(RoutingNodeMenu menu, Entries entries) {
        FilteredRoutingNodeBlockEntity tile = menu.tile;
        SideFilterConfig config = activeConfig(menu);
        if (tile == null || config == null) {
            return;
        }
        BlockPos pos = tile.getBlockPos();
        for (ItemEntry entry : entries.items()) {
            int slot = findItem(config, entry);
            if (slot >= 0) {
                int current = config.getItemAmount(slot);
                if (current > 0) {
                    writeItemAmount(pos, config, slot, clamp(current, entry.amount(), MAX_ITEM_AMOUNT));
                }
            } else {
                writeItem(pos, config, firstFreeItemSlot(config), entry);
            }
        }
        for (FluidEntry entry : entries.fluids()) {
            int slot = findFluid(config, entry);
            if (slot >= 0) {
                int current = config.getFluidAmount(slot);
                if (current > 0) {
                    writeFluidAmount(pos, config, slot, clamp(current, entry.amount(), MAX_FLUID_AMOUNT));
                }
            } else {
                writeFluid(pos, config, firstFreeFluidSlot(config), entry);
            }
        }
        menu.refreshGhostContainer();
    }

    public static void setItem(RoutingNodeMenu menu, int ghostSlot, ItemEntry entry) {
        SideFilterConfig config = activeConfig(menu);
        if (config == null) {
            return;
        }
        writeItem(menu.tile.getBlockPos(), config, menu.absoluteSlot(ghostSlot), entry);
        menu.refreshGhostContainer();
    }

    public static void setFluid(RoutingNodeMenu menu, int ghostSlot, FluidEntry fluid) {
        SideFilterConfig config = activeConfig(menu);
        if (config == null) {
            return;
        }
        writeFluid(menu.tile.getBlockPos(), config, menu.absoluteSlot(ghostSlot), fluid);
    }

    @Nullable
    private static SideFilterConfig activeConfig(RoutingNodeMenu menu) {
        if (menu.tile == null) {
            return null;
        }
        int side = menu.tile.getCurrentActiveSlot();
        return side >= 0 && side < 6 ? menu.tile.getSideFilter(side) : null;
    }

    private static void writeItem(BlockPos pos, SideFilterConfig config, int slot, ItemEntry entry) {
        config.setItemGhost(slot, entry.stack().copy());
        PacketDistributor.sendToServer(new RoutingNodeSetGhostPayload(pos, slot, entry.stack().copy()));
        if (entry.tagRule() != null) {
            config.setItemComponents(slot, Set.of(entry.tagRule()));
            PacketDistributor.sendToServer(new RoutingNodeSetComponentsPayload(pos, slot, List.of(entry.tagRule())));
        }
        if (entry.amount() > 0) {
            writeItemAmount(pos, config, slot, entry.amount());
        }
    }

    private static void writeItemAmount(BlockPos pos, SideFilterConfig config, int slot, int amount) {
        config.setItemAmount(slot, amount);
        PacketDistributor.sendToServer(new RoutingNodeSetAmountPayload(pos, false, slot, amount));
    }

    private static void writeFluid(BlockPos pos, SideFilterConfig config, int slot, FluidEntry entry) {
        config.setFluidGhost(slot, entry.stack().copy());
        PacketDistributor.sendToServer(new RoutingNodeSetFluidGhostPayload(pos, slot, entry.stack().copy()));
        if (entry.amount() > 0) {
            writeFluidAmount(pos, config, slot, entry.amount());
        }
    }

    private static void writeFluidAmount(BlockPos pos, SideFilterConfig config, int slot, int amount) {
        config.setFluidAmount(slot, amount);
        PacketDistributor.sendToServer(new RoutingNodeSetAmountPayload(pos, true, slot, amount));
    }

    private static int findItem(SideFilterConfig config, ItemEntry entry) {
        for (int i = 0; i < config.getItemSlotCount(); i++) {
            ItemStack ghost = config.getItemGhost(i);
            if (ghost.isEmpty()) {
                continue;
            }
            if (entry.tagRule() != null) {
                if (config.getItemComponents(i).contains(entry.tagRule())) {
                    return i;
                }
            } else if (config.getItemComponents(i).isEmpty() && ItemStack.isSameItemSameComponents(ghost, entry.stack())) {
                return i;
            }
        }
        return -1;
    }

    private static int findFluid(SideFilterConfig config, FluidEntry entry) {
        for (int i = 0; i < config.getFluidSlotCount(); i++) {
            FluidStack ghost = config.getFluidGhost(i);
            if (!ghost.isEmpty() && FluidStack.isSameFluidSameComponents(ghost, entry.stack())) {
                return i;
            }
        }
        return -1;
    }

    private static int firstFreeItemSlot(SideFilterConfig config) {
        for (int i = 0; i < config.getItemSlotCount(); i++) {
            if (config.getItemGhost(i).isEmpty()) {
                return i;
            }
        }
        return config.getItemSlotCount();
    }

    private static int firstFreeFluidSlot(SideFilterConfig config) {
        for (int i = 0; i < config.getFluidSlotCount(); i++) {
            if (config.getFluidGhost(i).isEmpty()) {
                return i;
            }
        }
        return config.getFluidSlotCount();
    }
}

package dev.wp.emisemble.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Animal Pen fills its interaction table from a server-side reload listener, so a remote client only has it if the
 * host's own join burst lands in time. This ships the page views the interaction category is built from.
 */
public record AnimalPenPayload(List<Page> pages) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AnimalPenPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("emisemble", "animal_pen_interactions"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AnimalPenPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.pages().size());
                for (Page page : payload.pages()) {
                    buf.writeResourceLocation(page.id());
                    buf.writeResourceLocation(page.entity());
                    buf.writeVarInt(page.rows().size());
                    for (Row row : page.rows()) {
                        buf.writeUtf(row.label());
                        writeStacks(buf, row.inputs());
                        writeStacks(buf, row.results());
                    }
                }
            },
            buf -> {
                int size = buf.readVarInt();
                List<Page> pages = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    ResourceLocation id = buf.readResourceLocation();
                    ResourceLocation entity = buf.readResourceLocation();
                    int count = buf.readVarInt();
                    List<Row> rows = new ArrayList<>(count);
                    for (int j = 0; j < count; j++) {
                        rows.add(new Row(buf.readUtf(), readStacks(buf), readStacks(buf)));
                    }
                    pages.add(new Page(id, entity, rows));
                }
                return new AnimalPenPayload(List.copyOf(pages));
            });

    public AnimalPenPayload {
        pages = List.copyOf(pages);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void writeStacks(RegistryFriendlyByteBuf buf, List<ItemStack> stacks) {
        buf.writeVarInt(stacks.size());
        for (ItemStack stack : stacks) {
            ItemStack.STREAM_CODEC.encode(buf, stack);
        }
    }

    private static List<ItemStack> readStacks(RegistryFriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<ItemStack> stacks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            stacks.add(ItemStack.STREAM_CODEC.decode(buf));
        }
        return List.copyOf(stacks);
    }

    /** One animal and every interaction it has in a pen. */
    public record Page(ResourceLocation id, ResourceLocation entity, List<Row> rows) {
        public Page {
            rows = List.copyOf(rows);
        }
    }

    /** One interaction: its own label key, the items it reacts to and what it yields. */
    public record Row(String label, List<ItemStack> inputs, List<ItemStack> results) {
        public Row {
            inputs = List.copyOf(inputs);
            results = List.copyOf(results);
        }
    }
}

package dev.wp.emisemble.network;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

public record RepairedImpetusPayload(Map<Item, Item> repaired) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RepairedImpetusPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("emisemble", "repaired_impetus"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RepairedImpetusPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.registry(Registries.ITEM), ByteBufCodecs.registry(Registries.ITEM)),
            RepairedImpetusPayload::repaired, RepairedImpetusPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

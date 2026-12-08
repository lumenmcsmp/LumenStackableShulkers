package dev.lumenmc.stackableshulkers.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** S2C: the server's shulker stack size, sent on join and whenever it changes. */
public record SizeInfo(int size) implements CustomPacketPayload {
    public static final Type<SizeInfo> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lumenstackableshulkers", "size_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SizeInfo> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, SizeInfo::size, SizeInfo::new);

    @Override
    public Type<SizeInfo> type() {
        return TYPE;
    }
}

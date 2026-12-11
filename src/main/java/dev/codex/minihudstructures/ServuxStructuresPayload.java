package dev.codex.minihudstructures;

import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Arrays;

public record ServuxStructuresPayload(byte[] data) implements CustomPacketPayload
{
    public static final Identifier CHANNEL = Identifier.fromNamespaceAndPath("servux", "structures");
    public static final Type<ServuxStructuresPayload> TYPE = new Type<>(CHANNEL);
    public static final StreamCodec<FriendlyByteBuf, ServuxStructuresPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeBytes(payload.data),
            buffer -> {
                final byte[] data = new byte[buffer.readableBytes()];
                buffer.readBytes(data);
                return new ServuxStructuresPayload(data);
            }
    );

    public ServuxStructuresPayload
    {
        data = Arrays.copyOf(data, data.length);
    }

    public static ServuxStructuresPayload withNbt(final int packetType, final CompoundTag tag)
    {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

        try
        {
            buffer.writeVarInt(packetType);
            buffer.writeNbt(tag);
            final byte[] data = new byte[buffer.readableBytes()];
            buffer.readBytes(data);
            return new ServuxStructuresPayload(data);
        }
        finally
        {
            buffer.release();
        }
    }

    @Override
    public Type<ServuxStructuresPayload> type()
    {
        return TYPE;
    }
}

package dev.codex.minihudstructures;

import java.io.ByteArrayOutputStream;

final class ServuxTransferBuffer
{
    private final int maxBytes;
    private int expectedSize = -1;
    private ByteArrayOutputStream received;

    ServuxTransferBuffer(final int maxBytes)
    {
        this.maxBytes = maxBytes;
    }

    byte[] accept(final byte[] slice)
    {
        int bodyOffset = 0;

        if (this.expectedSize < 0)
        {
            final DecodedVarInt length = decodeVarInt(slice);

            if (length.value() < 0 || length.value() > this.maxBytes)
            {
                this.reset();
                throw new IllegalArgumentException("Invalid Servux transfer size: " + length.value());
            }

            this.expectedSize = length.value();
            this.received = new ByteArrayOutputStream(this.expectedSize);
            bodyOffset = length.bytesRead();
        }

        this.received.write(slice, bodyOffset, slice.length - bodyOffset);

        if (this.received.size() < this.expectedSize)
        {
            return null;
        }

        if (this.received.size() > this.expectedSize)
        {
            this.reset();
            throw new IllegalArgumentException("Servux transfer exceeded its declared size");
        }

        final byte[] complete = this.received.toByteArray();
        this.reset();
        return complete;
    }

    void reset()
    {
        this.expectedSize = -1;
        this.received = null;
    }

    private static DecodedVarInt decodeVarInt(final byte[] data)
    {
        int value = 0;
        int position = 0;

        while (position < data.length && position < 5)
        {
            final int current = data[position] & 0xFF;
            value |= (current & 0x7F) << (position * 7);
            position++;

            if ((current & 0x80) == 0)
            {
                return new DecodedVarInt(value, position);
            }
        }

        throw new IllegalArgumentException("Incomplete or oversized VarInt");
    }

    private record DecodedVarInt(int value, int bytesRead)
    {
    }
}

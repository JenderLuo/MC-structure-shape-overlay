package dev.codex.minihudstructures;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServuxTransferBufferTest
{
    @Test
    void reassemblesSplitPayload()
    {
        final byte[] body = new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9};
        final byte[] first = frame(body, 0, 4);
        final ServuxTransferBuffer transfer = new ServuxTransferBuffer(1024);

        assertNull(transfer.accept(first));
        assertNull(transfer.accept(new byte[] {5, 6, 7}));
        assertArrayEquals(body, transfer.accept(new byte[] {8, 9}));
    }

    @Test
    void acceptsCompletePayloadInOneSlice()
    {
        final byte[] body = new byte[] {42, 43, 44};
        final ServuxTransferBuffer transfer = new ServuxTransferBuffer(1024);

        assertArrayEquals(body, transfer.accept(frame(body, 0, body.length)));
    }

    @Test
    void rejectsPayloadsAboveLimit()
    {
        final byte[] first = frame(new byte[32], 0, 1);
        final ServuxTransferBuffer transfer = new ServuxTransferBuffer(16);

        assertThrows(IllegalArgumentException.class, () -> transfer.accept(first));
    }

    @Test
    void rejectsExtraBytesAfterExpectedPayload()
    {
        final byte[] body = new byte[] {1, 2, 3};
        final byte[] first = frame(body, 0, 2);
        final ServuxTransferBuffer transfer = new ServuxTransferBuffer(1024);

        assertNull(transfer.accept(first));
        assertThrows(
                IllegalArgumentException.class,
                () -> transfer.accept(new byte[] {3, 4})
        );
    }

    private static byte[] frame(final byte[] body, final int offset, final int length)
    {
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeVarInt(output, body.length);
        output.write(body, offset, length);
        return output.toByteArray();
    }

    private static void writeVarInt(final ByteArrayOutputStream output, final int value)
    {
        int remaining = value;

        do
        {
            int current = remaining & 0x7F;
            remaining >>>= 7;

            if (remaining != 0)
            {
                current |= 0x80;
            }

            output.write(current);
        }
        while (remaining != 0);
    }
}

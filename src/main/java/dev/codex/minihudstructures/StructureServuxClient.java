package dev.codex.minihudstructures;

import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StructureServuxClient
{
    private static final int PROTOCOL_VERSION = 3;
    private static final int PACKET_S2C_METADATA = 1;
    private static final int PACKET_S2C_STRUCTURE_DATA = 2;
    private static final int PACKET_C2S_STRUCTURES_REGISTER = 3;
    private static final int PACKET_C2S_STRUCTURES_UNREGISTER = 4;
    private static final int MAX_TRANSFER_BYTES = 16 * 1024 * 1024;
    private static final long MAX_DECOMPRESSED_NBT_BYTES = 64L * 1024 * 1024;
    private static final int REQUEST_RETRY_TICKS = 100;
    private static final int MAX_REQUESTS = 3;

    private static ClientLevel lastLevel;
    private static boolean connected;
    private static boolean disabledSent;
    private static boolean mismatchReported;
    private static boolean unavailableReported;
    private static int requestCount;
    private static long lastRequestTick = Long.MIN_VALUE;
    private static final ServuxTransferBuffer TRANSFER = new ServuxTransferBuffer(MAX_TRANSFER_BYTES);

    private StructureServuxClient()
    {
    }

    public static void registerPayloads(final RegisterPayloadHandlersEvent event)
    {
        event.registrar("1")
                .optional()
                .playBidirectional(
                        ServuxStructuresPayload.TYPE,
                        ServuxStructuresPayload.CODEC,
                        (payload, context) -> {},
                        StructureServuxClient::handlePayload
                );
    }

    public static void restart()
    {
        resetTransfer();
        connected = false;
        disabledSent = false;
        mismatchReported = false;
        unavailableReported = false;
        requestCount = 0;
        lastRequestTick = Long.MIN_VALUE;
    }

    public static void tick(final Minecraft minecraft)
    {
        if (minecraft.level != lastLevel)
        {
            lastLevel = minecraft.level;
            restart();
            StructureOverlayState.clear();
        }

        if (minecraft.level == null || minecraft.getSingleplayerServer() != null)
        {
            restart();
            return;
        }

        if (!StructureOverlayConfig.ENABLED.get() || !StructureOverlayConfig.SERVUX_ENABLED.get())
        {
            if (connected && !disabledSent)
            {
                send(PACKET_C2S_STRUCTURES_UNREGISTER, new CompoundTag());
                disabledSent = true;
            }

            connected = false;
            resetTransfer();
            return;
        }

        if (minecraft.getConnection() == null || connected)
        {
            return;
        }

        if (requestCount >= MAX_REQUESTS)
        {
            if (!unavailableReported)
            {
                unavailableReported = true;
                showOverlayMessage(Component.translatable("message.minihud_structures_neo.servux_unavailable"));
            }

            return;
        }

        final long gameTime = minecraft.level.getGameTime();

        if (lastRequestTick == Long.MIN_VALUE || gameTime - lastRequestTick >= REQUEST_RETRY_TICKS)
        {
            lastRequestTick = gameTime;
            requestCount++;
            sendRegister();
        }
    }

    private static void sendRegister()
    {
        final CompoundTag tag = new CompoundTag();
        tag.putInt("version", PROTOCOL_VERSION);
        send(PACKET_C2S_STRUCTURES_REGISTER, tag);
    }

    private static void send(final int packetType, final CompoundTag tag)
    {
        try
        {
            ClientPacketDistributor.sendToServer(ServuxStructuresPayload.withNbt(packetType, tag));
        }
        catch (RuntimeException exception)
        {
            MinihudStructuresNeo.LOGGER.debug("Unable to send Servux message", exception);
        }
    }

    private static void handlePayload(
            final ServuxStructuresPayload payload,
            final IPayloadContext context
    )
    {
        final FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.wrappedBuffer(payload.data()));

        try
        {
            final int packetType = buffer.readVarInt();

            if (packetType == PACKET_S2C_METADATA)
            {
                handleMetadata(buffer.readNbt());
            }
            else if (packetType == PACKET_S2C_STRUCTURE_DATA)
            {
                final byte[] slice = new byte[buffer.readableBytes()];
                buffer.readBytes(slice);
                handleDataSlice(slice);
            }
        }
        catch (RuntimeException exception)
        {
            MinihudStructuresNeo.LOGGER.warn("Invalid Servux structure payload", exception);
            resetTransfer();
        }
        finally
        {
            buffer.release();
        }
    }

    private static void handleMetadata(final CompoundTag tag)
    {
        if (tag == null)
        {
            return;
        }

        final int version = tag.getIntOr("version", -1);
        final String servux = tag.getStringOr("servux", "?");

        if (version != PROTOCOL_VERSION || !servux.startsWith("servux-"))
        {
            if (!mismatchReported)
            {
                mismatchReported = true;
                showOverlayMessage(Component.translatable("message.minihud_structures_neo.servux_incompatible"));
                MinihudStructuresNeo.LOGGER.warn(
                        "Servux structures protocol mismatch: version {}, server {}",
                        version,
                        servux
                );
            }

            return;
        }

        connected = true;
        requestCount = MAX_REQUESTS;
        showOverlayMessage(Component.translatable("message.minihud_structures_neo.servux_connected"));
    }

    private static void handleDataSlice(final byte[] slice)
    {
        if (!connected)
        {
            return;
        }

        try
        {
            final byte[] complete = TRANSFER.accept(slice);

            if (complete != null)
            {
                decodeStructures(complete);
            }
        }
        catch (RuntimeException exception)
        {
            MinihudStructuresNeo.LOGGER.warn("Unable to assemble Servux structure data", exception);
            resetTransfer();
        }
    }

    private static void decodeStructures(final byte[] complete)
    {
        try
        {
            final CompoundTag root = readNbtPayload(complete);
            final ListTag structures = root.getListOrEmpty("Structures");
            final List<StructureBox> boxes = new ArrayList<>();

            for (int structureIndex = 0; structureIndex < structures.size(); structureIndex++)
            {
                final CompoundTag structure = structures.getCompoundOrEmpty(structureIndex);
                final String idText = structure.getStringOr("id", "");

                if (idText.isEmpty())
                {
                    continue;
                }

                final Identifier id;

                try
                {
                    id = Identifier.parse(idText);
                }
                catch (RuntimeException exception)
                {
                    continue;
                }

                final List<Box3> components = new ArrayList<>();
                final ListTag children = structure.getListOrEmpty("Children");

                for (int childIndex = 0; childIndex < children.size(); childIndex++)
                {
                    final int[] bounds = children.getCompoundOrEmpty(childIndex)
                            .getIntArray("BB")
                            .orElse(null);

                    if (bounds != null && bounds.length >= 6)
                    {
                        components.add(new Box3(
                                bounds[0],
                                bounds[1],
                                bounds[2],
                                bounds[3] + 1.0,
                                bounds[4] + 1.0,
                                bounds[5] + 1.0
                        ));
                    }
                }

                if (!components.isEmpty())
                {
                    boxes.add(new StructureBox(id, Box3.encompass(components), components));
                }
            }

            StructureOverlayState.setRemoteBoxes(boxes);
            MinihudStructuresNeo.LOGGER.debug("Received {} structures from Servux", boxes.size());
        }
        catch (Exception exception)
        {
            MinihudStructuresNeo.LOGGER.warn("Unable to decode Servux structure data", exception);
        }
    }

    private static CompoundTag readNbtPayload(final byte[] complete) throws Exception
    {
        if (complete.length < Integer.BYTES)
        {
            throw new IllegalArgumentException("Servux NBT payload is too short");
        }

        final ByteBuffer lengthBuffer = ByteBuffer.wrap(complete).order(ByteOrder.BIG_ENDIAN);
        final int compressedSize = lengthBuffer.getInt();

        if (compressedSize < 0 || compressedSize > complete.length - Integer.BYTES)
        {
            throw new IllegalArgumentException("Invalid Servux NBT size: " + compressedSize);
        }

        final byte[] compressed = new byte[compressedSize];
        System.arraycopy(complete, Integer.BYTES, compressed, 0, compressedSize);

        try
        {
            return NbtIo.readCompressed(
                    new ByteArrayInputStream(compressed),
                    NbtAccounter.create(MAX_DECOMPRESSED_NBT_BYTES)
            );
        }
        catch (Exception compressedException)
        {
            return NbtIo.read(
                    new DataInputStream(new ByteArrayInputStream(compressed)),
                    NbtAccounter.create(MAX_DECOMPRESSED_NBT_BYTES)
            );
        }
    }

    private static void showOverlayMessage(final Component message)
    {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player != null)
        {
            minecraft.gui.hud.setOverlayMessage(message, true);
        }
    }

    private static void resetTransfer()
    {
        TRANSFER.reset();
    }
}

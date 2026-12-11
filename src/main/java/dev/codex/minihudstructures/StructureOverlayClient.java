package dev.codex.minihudstructures;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.UUID;

public final class StructureOverlayClient
{
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    MinihudStructuresNeo.MOD_ID,
                    "main"
            )
    );

    private static final KeyMapping TOGGLE_OVERLAY = new KeyMapping(
            "key.minihud_structures_neo.toggle_overlay",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_H,
            CATEGORY,
            0
    );
    private static volatile UUID localPlayerId;
    private static volatile int clientRenderDistanceChunks = 12;

    private StructureOverlayClient()
    {
    }

    public static void registerKeys(final RegisterKeyMappingsEvent event)
    {
        event.registerCategory(CATEGORY);
        event.register(TOGGLE_OVERLAY);
    }

    public static void onClientTick(final ClientTickEvent.Post event)
    {
        while (TOGGLE_OVERLAY.consumeClick())
        {
            final boolean enabled = !StructureOverlayConfig.ENABLED.get();
            StructureOverlayConfig.ENABLED.set(enabled);
            StructureOverlayState.requestRefresh();
            StructureServuxClient.restart();

            final Minecraft minecraft = Minecraft.getInstance();

            if (minecraft.player != null)
            {
                minecraft.gui.hud.setOverlayMessage(
                        Component.translatable(enabled
                                ? "message.minihud_structures_neo.enabled"
                                : "message.minihud_structures_neo.disabled"),
                        true
                );
            }
        }

        final Minecraft minecraft = Minecraft.getInstance();
        StructureServuxClient.tick(minecraft);
        final ClientLevel level = minecraft.level;

        if (level == null)
        {
            StructureOverlayState.clear();
            localPlayerId = null;
        }
        else if (minecraft.player != null)
        {
            localPlayerId = minecraft.player.getUUID();
            clientRenderDistanceChunks = minecraft.options.renderDistance().get();
        }
    }

    public static void onServerTick(final ServerTickEvent.Post event)
    {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.getSingleplayerServer() != event.getServer() || minecraft.player == null)
        {
            return;
        }

        final List<ServerPlayer> players = event.getServer().getPlayerList().getPlayers();

        if (players.isEmpty() || localPlayerId == null)
        {
            StructureOverlayState.clear();
            return;
        }

        final ServerPlayer player = event.getServer().getPlayerList().getPlayer(localPlayerId);

        if (player == null)
        {
            StructureOverlayState.clear();
            return;
        }

        final ServerLevel level = player.level();

        StructureOverlayState.tick(
                player,
                level,
                event.getServer().getTickCount(),
                clientRenderDistanceChunks
        );
    }
}

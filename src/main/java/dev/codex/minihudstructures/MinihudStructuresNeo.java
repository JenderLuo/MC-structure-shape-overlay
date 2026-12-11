package dev.codex.minihudstructures;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(value = MinihudStructuresNeo.MOD_ID, dist = Dist.CLIENT)
public final class MinihudStructuresNeo
{
    public static final String MOD_ID = "minihud_structures_neo";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MinihudStructuresNeo(final IEventBus modEventBus, final ModContainer container)
    {
        container.registerConfig(ModConfig.Type.CLIENT, StructureOverlayConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(StructureOverlayClient::registerKeys);
        modEventBus.addListener(StructureServuxClient::registerPayloads);
        NeoForge.EVENT_BUS.addListener(StructureOverlayClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(StructureOverlayClient::onServerTick);
        NeoForge.EVENT_BUS.addListener(StructureOverlayRenderer::onSubmitCustomGeometry);
    }
}

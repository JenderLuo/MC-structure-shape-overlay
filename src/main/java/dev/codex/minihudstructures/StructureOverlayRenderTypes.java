package dev.codex.minihudstructures;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class StructureOverlayRenderTypes
{
    private StructureOverlayRenderTypes()
    {
    }

    public static RenderType throughFilledBox()
    {
        return LazyTypes.THROUGH_FILLED_BOX;
    }

    private static final class LazyTypes
    {
        private static final RenderType THROUGH_FILLED_BOX = RenderType.create(
                MinihudStructuresNeo.MOD_ID + "_structure_boxes_through",
                RenderSetup.builder(RenderPipelines.SUNRISE_SUNSET).createRenderSetup()
        );
    }
}

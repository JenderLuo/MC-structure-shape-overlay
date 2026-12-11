package dev.codex.minihudstructures;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.List;

public final class StructureOverlayRenderer
{
    private static final boolean IRIS_LOADED = ModList.get().isLoaded("iris");

    private StructureOverlayRenderer()
    {
    }

    public static void onSubmitCustomGeometry(final SubmitCustomGeometryEvent event)
    {
        if (!StructureOverlayConfig.ENABLED.get())
        {
            return;
        }

        final List<StructureBox> structures = StructureOverlayState.boxes();

        if (structures.isEmpty())
        {
            return;
        }

        final PoseStack poseStack = event.getPoseStack();
        final Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        final SubmitNodeCollector collector = event.getSubmitNodeCollector();
        // Iris cannot resolve custom no-depth pipelines, so keep the standard
        // translucent fill visible instead of dropping the whole draw.
        final boolean renderThrough = StructureOverlayConfig.RENDER_THROUGH.get() && !IRIS_LOADED;
        final int fillColor = StructureOverlayConfig.fillArgb();

        for (final StructureBox structure : structures)
        {
            for (final Box3 component : structure.components())
            {
                submitBox(poseStack, collector, camera, component, fillColor, renderThrough);
            }
        }
    }

    private static void submitBox(
            final PoseStack poseStack,
            final SubmitNodeCollector collector,
            final Vec3 camera,
            final Box3 box,
            final int color,
            final boolean renderThrough
    )
    {
        final double x = box.minX() - camera.x;
        final double y = box.minY() - camera.y;
        final double z = box.minZ() - camera.z;
        final float width = (float) (box.maxX() - box.minX());
        final float height = (float) (box.maxY() - box.minY());
        final float depth = (float) (box.maxZ() - box.minZ());

        poseStack.pushPose();
        poseStack.translate(x, y, z);

        final var renderType = renderThrough
                ? StructureOverlayRenderTypes.throughFilledBox()
                : RenderTypes.debugFilledBox();

        collector.submitCustomGeometry(
                poseStack,
                renderType,
                renderThrough
                        ? (pose, buffer) -> drawFilledBoxBothSides(buffer, pose, width, height, depth, color)
                        : (pose, buffer) -> drawFilledBox(buffer, pose, width, height, depth, color)
        );

        poseStack.popPose();
    }

    private static void drawFilledBox(
            final com.mojang.blaze3d.vertex.VertexConsumer buffer,
            final PoseStack.Pose pose,
            final float x,
            final float y,
            final float z,
            final int color
    )
    {
        quad(buffer, pose, 0, 0, 0, x, 0, 0, x, y, 0, 0, y, 0, color);
        quad(buffer, pose, x, 0, z, 0, 0, z, 0, y, z, x, y, z, color);
        quad(buffer, pose, 0, 0, z, 0, 0, 0, 0, y, 0, 0, y, z, color);
        quad(buffer, pose, x, 0, 0, x, 0, z, x, y, z, x, y, 0, color);
        quad(buffer, pose, 0, y, 0, x, y, 0, x, y, z, 0, y, z, color);
        quad(buffer, pose, 0, 0, z, x, 0, z, x, 0, 0, 0, 0, 0, color);
    }

    private static void drawFilledBoxBothSides(
            final com.mojang.blaze3d.vertex.VertexConsumer buffer,
            final PoseStack.Pose pose,
            final float x,
            final float y,
            final float z,
            final int color
    )
    {
        drawFilledBox(buffer, pose, x, y, z, color);
        quadReversed(buffer, pose, 0, 0, 0, x, 0, 0, x, y, 0, 0, y, 0, color);
        quadReversed(buffer, pose, x, 0, z, 0, 0, z, 0, y, z, x, y, z, color);
        quadReversed(buffer, pose, 0, 0, z, 0, 0, 0, 0, y, 0, 0, y, z, color);
        quadReversed(buffer, pose, x, 0, 0, x, 0, z, x, y, z, x, y, 0, color);
        quadReversed(buffer, pose, 0, y, 0, x, y, 0, x, y, z, 0, y, z, color);
        quadReversed(buffer, pose, 0, 0, z, x, 0, z, x, 0, 0, 0, 0, 0, color);
    }

    private static void quad(
            final com.mojang.blaze3d.vertex.VertexConsumer buffer,
            final PoseStack.Pose pose,
            final float x0,
            final float y0,
            final float z0,
            final float x1,
            final float y1,
            final float z1,
            final float x2,
            final float y2,
            final float z2,
            final float x3,
            final float y3,
            final float z3,
            final int color
    )
    {
        buffer.addVertex(pose, x0, y0, z0).setColor(color);
        buffer.addVertex(pose, x1, y1, z1).setColor(color);
        buffer.addVertex(pose, x2, y2, z2).setColor(color);
        buffer.addVertex(pose, x3, y3, z3).setColor(color);
    }

    private static void quadReversed(
            final com.mojang.blaze3d.vertex.VertexConsumer buffer,
            final PoseStack.Pose pose,
            final float x0,
            final float y0,
            final float z0,
            final float x1,
            final float y1,
            final float z1,
            final float x2,
            final float y2,
            final float z2,
            final float x3,
            final float y3,
            final float z3,
            final int color
    )
    {
        buffer.addVertex(pose, x3, y3, z3).setColor(color);
        buffer.addVertex(pose, x2, y2, z2).setColor(color);
        buffer.addVertex(pose, x1, y1, z1).setColor(color);
        buffer.addVertex(pose, x0, y0, z0).setColor(color);
    }
}

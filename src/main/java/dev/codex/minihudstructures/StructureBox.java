package dev.codex.minihudstructures;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

public record StructureBox(Identifier id, Box3 main, List<Box3> components)
{
    public StructureBox
    {
        components = List.copyOf(components);
    }

    public static Box3 fromVanillaBounds(final BoundingBox box)
    {
        return new Box3(
                box.minX(),
                box.minY(),
                box.minZ(),
                box.maxX() + 1.0,
                box.maxY() + 1.0,
                box.maxZ() + 1.0
        );
    }
}

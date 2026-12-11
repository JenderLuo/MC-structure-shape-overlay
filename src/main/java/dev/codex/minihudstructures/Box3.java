package dev.codex.minihudstructures;

import java.util.Collection;

/**
 * Immutable world-space box. Coordinates use Minecraft's double precision.
 */
public record Box3(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)
{
    public Box3
    {
        if (minX > maxX || minY > maxY || minZ > maxZ)
        {
            throw new IllegalArgumentException("Box minimum must not exceed maximum");
        }
    }

    public static Box3 encompass(final Collection<Box3> boxes)
    {
        if (boxes.isEmpty())
        {
            throw new IllegalArgumentException("Cannot encompass an empty collection");
        }

        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;

        for (final Box3 box : boxes)
        {
            minX = Math.min(minX, box.minX);
            minY = Math.min(minY, box.minY);
            minZ = Math.min(minZ, box.minZ);
            maxX = Math.max(maxX, box.maxX);
            maxY = Math.max(maxY, box.maxY);
            maxZ = Math.max(maxZ, box.maxZ);
        }

        return new Box3(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public Box3 expand(final double amount)
    {
        if (amount < 0.0)
        {
            throw new IllegalArgumentException("Expansion must be non-negative");
        }

        return new Box3(
                this.minX - amount,
                this.minY - amount,
                this.minZ - amount,
                this.maxX + amount,
                this.maxY + amount,
                this.maxZ + amount
        );
    }

    public boolean intersects(final Box3 other)
    {
        return this.minX <= other.maxX && this.maxX >= other.minX &&
               this.minY <= other.maxY && this.maxY >= other.minY &&
               this.minZ <= other.maxZ && this.maxZ >= other.minZ;
    }
}

package dev.codex.minihudstructures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StructureOverlayState
{
    private static final int TERRAIN_ADJUSTMENT_PADDING = 12;
    private static final int MOVEMENT_REFRESH_DISTANCE = 16;
    private static final Logger LOGGER = MinihudStructuresNeo.LOGGER;

    private static volatile List<StructureBox> boxes = List.of();
    private static BlockPos lastPlayerPos;
    private static ChunkPos lastChunkPos;
    private static Object lastServerLevel;
    private static long lastScanTick = Long.MIN_VALUE;
    private static boolean refreshRequested = true;

    private StructureOverlayState()
    {
    }

    public static List<StructureBox> boxes()
    {
        return boxes;
    }

    public static void requestRefresh()
    {
        refreshRequested = true;
    }

    public static void setRemoteBoxes(final List<StructureBox> remoteBoxes)
    {
        boxes = List.copyOf(remoteBoxes);
        lastPlayerPos = null;
        lastChunkPos = null;
        lastServerLevel = null;
        lastScanTick = Long.MIN_VALUE;
        refreshRequested = true;
    }

    public static void clear()
    {
        boxes = List.of();
        lastPlayerPos = null;
        lastChunkPos = null;
        lastServerLevel = null;
        lastScanTick = Long.MIN_VALUE;
        refreshRequested = true;
    }

    public static void tick(
            final ServerPlayer player,
            final ServerLevel level,
            final long tick,
            final int clientRenderDistance
    )
    {
        if (!StructureOverlayConfig.ENABLED.get())
        {
            clear();
            return;
        }

        final BlockPos pos = player.blockPosition();
        final ChunkPos chunkPos = player.chunkPosition();
        final long interval = StructureOverlayConfig.UPDATE_INTERVAL_TICKS.get();
        final boolean moved = lastPlayerPos == null ||
                Math.abs(pos.getX() - lastPlayerPos.getX()) >= MOVEMENT_REFRESH_DISTANCE ||
                Math.abs(pos.getY() - lastPlayerPos.getY()) >= MOVEMENT_REFRESH_DISTANCE ||
                Math.abs(pos.getZ() - lastPlayerPos.getZ()) >= MOVEMENT_REFRESH_DISTANCE;
        final boolean worldChanged = lastServerLevel != level || lastChunkPos == null ||
                lastChunkPos.x() != chunkPos.x() || lastChunkPos.z() != chunkPos.z();
        final boolean dimensionChanged = lastServerLevel != level;
        final boolean intervalElapsed = lastScanTick == Long.MIN_VALUE || tick - lastScanTick >= interval;

        if (!refreshRequested && !dimensionChanged && !intervalElapsed)
        {
            return;
        }

        if (!refreshRequested && !dimensionChanged && !worldChanged && !moved)
        {
            return;
        }

        refreshRequested = false;
        lastPlayerPos = pos.immutable();
        lastChunkPos = chunkPos;
        lastServerLevel = level;
        lastScanTick = tick;
        boxes = scan(level, pos, clientRenderDistance);
    }

    private static List<StructureBox> scan(
            final ServerLevel level,
            final BlockPos center,
            final int clientRenderDistance
    )
    {
        final int configuredRadius = StructureOverlayConfig.SCAN_RADIUS_CHUNKS.get();
        final int radiusChunks = configuredRadius > 0
                ? configuredRadius
                : Math.min(32, clientRenderDistance + 4);
        final int maxRange = radiusChunks << 4;
        final int centerChunkX = center.getX() >> 4;
        final int centerChunkZ = center.getZ() >> 4;
        final List<StructureBox> found = new ArrayList<>();
        final Set<String> seen = new HashSet<>();

        for (int chunkZ = centerChunkZ - radiusChunks; chunkZ <= centerChunkZ + radiusChunks; chunkZ++)
        {
            for (int chunkX = centerChunkX - radiusChunks; chunkX <= centerChunkX + radiusChunks; chunkX++)
            {
                final ChunkAccess chunk;

                try
                {
                    chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.STRUCTURE_REFERENCES, false);
                }
                catch (RuntimeException exception)
                {
                    continue;
                }

                if (chunk == null)
                {
                    continue;
                }

                for (final Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet())
                {
                    final StructureStart start = entry.getValue();

                    if (!start.isValid() || !withinRange(start.getBoundingBox(), center, maxRange))
                    {
                        continue;
                    }

                    final Identifier id = level.registryAccess()
                            .lookupOrThrow(Registries.STRUCTURE)
                            .getKey(entry.getKey());

                    if (id == null)
                    {
                        continue;
                    }

                    final StructureBox structureBox = makeBox(id, entry.getKey(), start);
                    final Box3 main = structureBox.main();
                    final String key = id + ":" + main.minX() + "," + main.minY() + "," + main.minZ() +
                            ":" + main.maxX() + "," + main.maxY() + "," + main.maxZ();

                    if (seen.add(key))
                    {
                        found.add(structureBox);
                    }
                }
            }
        }

        LOGGER.debug("Scanned {} structures around {}", found.size(), center);
        return List.copyOf(found);
    }

    private static StructureBox makeBox(
            final Identifier id,
            final Structure structure,
            final StructureStart start
    )
    {
        final List<Box3> components = new ArrayList<>(start.getPieces().size());

        for (final StructurePiece piece : start.getPieces())
        {
            components.add(StructureBox.fromVanillaBounds(piece.getBoundingBox()));
        }

        Box3 main = StructureBox.fromVanillaBounds(start.getBoundingBox());

        if (!components.isEmpty())
        {
            main = encompass(main, Box3.encompass(components));
        }

        if (structure.terrainAdaptation() != TerrainAdjustment.NONE)
        {
            main = main.expand(TERRAIN_ADJUSTMENT_PADDING);
        }

        return new StructureBox(id, main, components);
    }

    private static Box3 encompass(final Box3 first, final Box3 second)
    {
        return new Box3(
                Math.min(first.minX(), second.minX()),
                Math.min(first.minY(), second.minY()),
                Math.min(first.minZ(), second.minZ()),
                Math.max(first.maxX(), second.maxX()),
                Math.max(first.maxY(), second.maxY()),
                Math.max(first.maxZ(), second.maxZ())
        );
    }

    private static boolean withinRange(final BoundingBox box, final BlockPos center, final int maxRange)
    {
        return box.maxX() >= center.getX() - maxRange &&
               box.minX() <= center.getX() + maxRange &&
               box.maxZ() >= center.getZ() - maxRange &&
               box.minZ() <= center.getZ() + maxRange;
    }
}

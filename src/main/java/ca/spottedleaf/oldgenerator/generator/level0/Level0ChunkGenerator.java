package ca.spottedleaf.oldgenerator.generator.level0;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;

import java.util.Random;

/**
 * Deterministic Level 0 generator. The layout is derived from world
 * coordinates, so chunk order cannot create seams or change the result.
 */
public final class Level0ChunkGenerator extends ChunkGenerator {
    public static final int FLOOR_Y = 32;
    private static final int ROOM_SIZE = 8;
    private static final int WALL_TOP_Y = FLOOR_Y + 4;
    private static final int CEILING_Y = FLOOR_Y + 5;

    @Override
    public boolean isParallelCapable() {
        return true;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return false;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return false;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return false;
    }

    @Override
    public ChunkData generateChunkData(World world, Random random, int chunkX, int chunkZ, BiomeGrid biome) {
        ChunkData data = createChunkData(world);
        // Bulk fills are substantially cheaper than setting the same blocks in every column.
        data.setRegion(0, FLOOR_Y - 1, 0, 16, FLOOR_Y, 16, Material.SMOOTH_STONE);
        data.setRegion(0, FLOOR_Y, 0, 16, FLOOR_Y + 1, 16, Material.YELLOW_TERRACOTTA);
        data.setRegion(0, CEILING_Y, 0, 16, CEILING_Y + 1, 16, Material.YELLOW_CONCRETE);
        data.setRegion(0, CEILING_Y + 1, 0, 16, CEILING_Y + 2, 16, Material.SMOOTH_STONE);

        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int x = (chunkX << 4) + localX;
                int z = (chunkZ << 4) + localZ;
                biome.setBiome(localX, localZ, org.bukkit.block.Biome.PLAINS);
                decorateFloorAndLights(data, x, z, localX, localZ);
                placeBoundary(data, x, z, localX, localZ);
                placeInterior(data, x, z, localX, localZ);
            }
        }
        return data;
    }

    private static void decorateFloorAndLights(ChunkData data, int x, int z, int localX, int localZ) {
        if (Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0) {
            data.setBlock(localX, CEILING_Y, localZ, Material.OCHRE_FROGLIGHT);
        }
    }

    private static void placeBoundary(ChunkData data, int x, int z, int localX, int localZ) {
        boolean vertical = Math.floorMod(x, ROOM_SIZE) == 0;
        boolean horizontal = Math.floorMod(z, ROOM_SIZE) == 0;
        if (!vertical && !horizontal) {
            return;
        }

        boolean opening = vertical
                ? isVerticalOpening(Math.floorDiv(x, ROOM_SIZE), Math.floorDiv(z, ROOM_SIZE), z)
                : isHorizontalOpening(Math.floorDiv(x, ROOM_SIZE), Math.floorDiv(z, ROOM_SIZE), x);
        if (opening) {
            return;
        }

        Material wall = Math.floorMod(hash(Math.floorDiv(x, ROOM_SIZE), Math.floorDiv(z, ROOM_SIZE)), 5) == 0
                ? Material.BAMBOO_PLANKS : Material.YELLOW_TERRACOTTA;
        for (int y = FLOOR_Y + 1; y <= WALL_TOP_Y; y++) {
            data.setBlock(localX, y, localZ, wall);
        }
    }

    private static boolean isVerticalOpening(int roomX, int roomZ, int z) {
        if (Math.floorMod(z, ROOM_SIZE) != 3 && Math.floorMod(z, ROOM_SIZE) != 4) {
            return false;
        }
        if (roomX == 0) {
            return true;
        }
        int value = hash(roomX, roomZ);
        return (value & 3) != 0 || Math.floorMod(hash(roomX * 31 + 7, roomZ * 17 + 3), 13) == 0;
    }

    private static boolean isHorizontalOpening(int roomX, int roomZ, int x) {
        if (Math.floorMod(x, ROOM_SIZE) != 3 && Math.floorMod(x, ROOM_SIZE) != 4) {
            return false;
        }
        if (roomZ == 0) {
            return true;
        }
        int value = hash(roomX * 13 + 5, roomZ * 29 + 9);
        return (value & 3) != 0 || Math.floorMod(value, 13) == 0;
    }

    /** Adds the source generator's sparse pillars and low walls without sealing corridors. */
    private static void placeInterior(ChunkData data, int x, int z, int localX, int localZ) {
        if (Math.floorMod(x, ROOM_SIZE) == 0 || Math.floorMod(z, ROOM_SIZE) == 0) {
            return;
        }
        int roomX = Math.floorDiv(x, ROOM_SIZE);
        int roomZ = Math.floorDiv(z, ROOM_SIZE);
        int region = Math.floorMod(hash(roomX, roomZ), 3);
        int inX = Math.floorMod(x, ROOM_SIZE);
        int inZ = Math.floorMod(z, ROOM_SIZE);

        if (region == 2 && inX == 2 && inZ == 2) {
            for (int y = FLOOR_Y + 1; y <= WALL_TOP_Y; y++) {
                data.setBlock(localX, y, localZ, Material.YELLOW_TERRACOTTA);
            }
        } else if (region == 1 && inX == 3 && inZ == 1) {
            for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 2; y++) {
                data.setBlock(localX, y, localZ, Material.BAMBOO_PLANKS);
            }
        }
    }

    private static int hash(int x, int z) {
        int value = x * 0x45d9f3b + z * 0x119de1f3;
        value ^= value >>> 16;
        value *= 0x45d9f3b;
        return value ^ (value >>> 16);
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 4.5D, FLOOR_Y + 1.0D, 4.5D);
    }

    @Override
    public boolean canSpawn(World world, int x, int z) {
        return true;
    }
}

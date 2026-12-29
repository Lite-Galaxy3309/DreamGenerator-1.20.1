package ca.spottedleaf.oldgenerator.generator.b173;

import ca.spottedleaf.oldgenerator.generator.b173.nether.ChunkProviderHell173;
import ca.spottedleaf.oldgenerator.generator.b173.overworld.ChunkProviderAlpha173;
import ca.spottedleaf.oldgenerator.generator.b173.overworld.ChunkProviderAlphaWinter173;
import ca.spottedleaf.oldgenerator.generator.b173.overworld.ChunkProviderGenerate173;
import ca.spottedleaf.oldgenerator.generator.b173.overworld.ChunkProviderInfdev173;
import ca.spottedleaf.oldgenerator.generator.b173.overworld.InfdevHeightmap173;
import ca.spottedleaf.oldgenerator.generator.b173.sky.ChunkProviderSky173;
import ca.spottedleaf.oldgenerator.util.BlockConstants;
import ca.spottedleaf.oldgenerator.world.WorldBlockAccess;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import java.util.ArrayDeque;
import java.util.Random;
import java.util.WeakHashMap;

public final class Beta173ChunkGenerator extends ChunkGenerator {

    private final WeakHashMap<World, ArrayDeque<ChunkProviderGenerate173>> cachedOverworldGenerators = new WeakHashMap<>();
    private final WeakHashMap<World, ArrayDeque<ChunkProviderHell173>> cachedNetherGenerators = new WeakHashMap<>();
    private final WeakHashMap<World, ArrayDeque<ChunkProviderSky173>> cachedSkyGenerators = new WeakHashMap<>();

    public final boolean isSkyLands;

    /** true = Alpha 1.1.2_01 主世界地形(而不是 Beta 1.7.3)。 */
    public final boolean isAlpha;

    /** true = InfDev 227 主世界地形(高度图驱动,不是 3D 密度场)。优先于 {@link #isAlpha}。 */
    public final boolean isInfdev;

    /** true = Alpha 1.1.x 的「雪世界」(Alpha winter)。此时 {@link #isAlpha} 也必须为 true。 */
    public final boolean isAlphaWinter;

    public Beta173ChunkGenerator(final boolean isSkyLands) {
        this(isSkyLands, false, false, false);
    }

    public Beta173ChunkGenerator(final boolean isSkyLands, final boolean isAlpha) {
        this(isSkyLands, isAlpha, false, false);
    }

    public Beta173ChunkGenerator(final boolean isSkyLands, final boolean isAlpha, final boolean isInfdev) {
        this(isSkyLands, isAlpha, isInfdev, false);
    }

    public Beta173ChunkGenerator(final boolean isSkyLands, final boolean isAlpha, final boolean isInfdev,
                                 final boolean isAlphaWinter) {
        this.isSkyLands = isSkyLands;
        this.isAlpha = isAlpha || isAlphaWinter;
        this.isInfdev = isInfdev;
        this.isAlphaWinter = isAlphaWinter;
    }

    public ChunkProviderGenerate173 getOverworldGenerator(World world) {
        ChunkProviderGenerate173 ret;
        synchronized (this.cachedOverworldGenerators) {
            ret = this.cachedOverworldGenerators.computeIfAbsent(world, (key) -> new ArrayDeque<>()).pollFirst();
        }

        if (ret == null) {
            if (this.isInfdev) {
                ret = new ChunkProviderInfdev173(world, world.getSeed());
            } else if (this.isAlphaWinter) {
                ret = new ChunkProviderAlphaWinter173(world, world.getSeed());
            } else if (this.isAlpha) {
                ret = new ChunkProviderAlpha173(world, world.getSeed());
            } else {
                ret = new ChunkProviderGenerate173(world, world.getSeed());
            }
        }

        return ret;
    }

    public void returnOverworldGenerator(ChunkProviderGenerate173 generator, World world) {
        synchronized (this.cachedOverworldGenerators) {
            this.cachedOverworldGenerators.get(world).addLast(generator);
        }
    }

    public ChunkProviderHell173 getNetherGenerator(World world) {
        ChunkProviderHell173 ret;
        synchronized (this.cachedNetherGenerators) {
            ret = this.cachedNetherGenerators.computeIfAbsent(world, (key) -> new ArrayDeque<>()).pollFirst();
        }

        if (ret == null) {
            ret = new ChunkProviderHell173(world, world.getSeed());
        }

        return ret;
    }

    public void returnNetherGenerator(ChunkProviderHell173 generator, World world) {
        synchronized (this.cachedNetherGenerators) {
            this.cachedNetherGenerators.get(world).addLast(generator);
        }
    }

    public ChunkProviderSky173 getSkyGenerator(World world) {
        ChunkProviderSky173 ret;
        synchronized (this.cachedSkyGenerators) {
            ret = this.cachedSkyGenerators.computeIfAbsent(world, (key) -> new ArrayDeque<>()).pollFirst();
        }

        if (ret == null) {
            ret = new ChunkProviderSky173(world, world.getSeed());
        }

        return ret;
    }

    public void returnSkyGenerator(ChunkProviderSky173 generator, World world) {
        synchronized (this.cachedSkyGenerators) {
            this.cachedSkyGenerators.get(world).addLast(generator);
        }
    }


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
    public ChunkData generateChunkData(World world, Random random, int x, int z, BiomeGrid biome) {
        ChunkData ret = this.createChunkData(world);
        switch (world.getEnvironment()) {
            case NORMAL: {
                if (!this.isSkyLands) {
                    ChunkProviderGenerate173 generator = this.getOverworldGenerator(world);
                    try {
                        generator.generateUnpopulatedChunkData(ret, x, z, biome);
                    } finally {
                        this.returnOverworldGenerator(generator, world);
                    }
                    return ret;
                } else {
                    ChunkProviderSky173 generator = this.getSkyGenerator(world);
                    try {
                        generator.generateUnpopulatedChunkData(ret, x, z, biome);
                    } finally {
                        this.returnSkyGenerator(generator, world);
                    }
                    return ret;
                }
            }
            case NETHER: {
                ChunkProviderHell173 generator = this.getNetherGenerator(world);
                try {
                    generator.generateUnpopulatedChunkData(ret, x, z, biome);
                } finally {
                    this.returnNetherGenerator(generator, world);
                }
                return ret;
            }
            default:
                throw new IllegalArgumentException("Invalid environment: " + world.getEnvironment());
        }
    }

    public void runPopulators(World world, Chunk chunk) {
        switch (world.getEnvironment()) {
            case NORMAL: {
                if (!this.isSkyLands) {
                    ChunkProviderGenerate173 generator = this.getOverworldGenerator(world);
                    try {
                        generator.populateChunk(new WorldBlockAccess(world), chunk.getX(), chunk.getZ()); // TODO limited access
                    } finally {
                        this.returnOverworldGenerator(generator, world);
                    }
                    return;
                } else {
                    ChunkProviderSky173 generator = this.getSkyGenerator(world);
                    try {
                        generator.populateChunk(new WorldBlockAccess(world), chunk.getX(), chunk.getZ()); // TODO limited access
                    } finally {
                        this.returnSkyGenerator(generator, world);
                    }
                    return;
                }
            }
            case NETHER: {
                ChunkProviderHell173 generator = this.getNetherGenerator(world);
                try {
                    generator.populateChunk(new WorldBlockAccess(world), chunk.getX(), chunk.getZ()); // TODO limited access
                } finally {
                    this.returnNetherGenerator(generator, world);
                }
                return;
            }
            default:
                throw new IllegalArgumentException("Invalid environment: " + world.getEnvironment());
        }
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        if (world.getEnvironment() == World.Environment.THE_END) {
            throw new IllegalStateException("Invalid environment: " + world.getEnvironment());
        }

        if (world.getEnvironment() == World.Environment.NETHER) {
            // Alpha 1.2.0_02(万圣节更新)引入的下界:128 格高的巨洞,顶上封着基岩(y>=127-rand(5))。
            // canSpawn 那套“从 y=63 往上找”的逻辑在洞里基本永远落在空气上,
            // 会一直随机游走、边找边生成区块,所以这里改成从中间往下找第一块能站的地面。
            for (int y = 100; y > 8; --y) {
                final Material floor = world.getBlockAt(0, y - 1, 0).getType();
                if (floor != Material.AIR && floor != Material.LAVA && floor != Material.BEDROCK
                        && world.getBlockAt(0, y, 0).isEmpty()
                        && world.getBlockAt(0, y + 1, 0).isEmpty()) {
                    return new Location(world, 0.5D, y, 0.5D);
                }
            }
            // 万一 (0,0) 整列都被岩浆/基岩占了,给个中间高度,让原版的出生点修正接手。
            return new Location(world, 0.5D, 48.0D, 0.5D);
        }

        if (this.isInfdev) {
            // InfDev 227:半径 1024 内大约一半是水,靠 canSpawn 随机游走会边找边生成大量区块。
            // 高度图是纯数学的,直接拿它扫一圈,不用加载任何方块就能挑到一块水面以上的陆地。
            final InfdevHeightmap173 column = new InfdevHeightmap173(world.getSeed());
            final double[] scratch = new double[1];

            for (int ring = 16; ring <= 512; ring += 16) {
                for (int step = -ring; step <= ring; step += 16) {
                    Location hit = infdevSpawnAt(world, column, scratch, 32 + step, 32 - ring);
                    if (hit == null) hit = infdevSpawnAt(world, column, scratch, 32 + step, 32 + ring);
                    if (hit == null) hit = infdevSpawnAt(world, column, scratch, 32 - ring, 32 + step);
                    if (hit == null) hit = infdevSpawnAt(world, column, scratch, 32 + ring, 32 + step);
                    if (hit != null) {
                        return hit;
                    }
                }
            }

            // 极端情况(附近全是海):退回原点上方,让原版的出生点修正逻辑接手。
            return new Location(world, 32.0, InfdevHeightmap173.SEA_LEVEL + 2.0, 32.0);
        }

        int x = 0;
        int z = 0;

        while (!this.canSpawn(world, x, z)) {
            x += random.nextInt(64) - random.nextInt(64);
            z += random.nextInt(64) - random.nextInt(64);
        }

        return new Location(world, x, 64.0, z);
    }

    /** 该列如果在水面以上且高度合理,就返回一个站得住的出生点;否则返回 null。 */
    private static Location infdevSpawnAt(World world, InfdevHeightmap173 column, double[] scratch, int x, int z) {
        // x==0 / z==0 是黑曜石边墙,不能拿来当出生点。
        if (x == 0 || z == 0) {
            return null;
        }

        final int height = column.sample(scratch, x, z);
        if (height <= InfdevHeightmap173.SEA_LEVEL || height >= 120) {
            return null;
        }

        return new Location(world, x + 0.5D, height + 1.0D, z + 0.5D);
    }

    @Override
    public boolean canSpawn(World world, int x, int z) {
        if (world.getEnvironment() == World.Environment.NORMAL) {
            int y;
            for (y = 63; !world.getBlockAt(x, y + 1, z).isEmpty(); ++y) {}

            if (this.isInfdev) {
                // InfDev 地表是草/泥土/石头,不能像 b173 那样要求沙子。
                final Material type = world.getBlockAt(x, y, z).getType();
                return type != Material.WATER && type != Material.LAVA && LegacyUtil173.Material_isSolid(type);
            }

            if (!this.isSkyLands) {
                return world.getBlockAt(x, y, z).getType() == Material.SAND;
            } else {
                final Material type = world.getBlockAt(x, y, z).getType();
                return !BlockConstants.isAir(type) && LegacyUtil173.Material_isSolid(type);
            }
        } else { // assume nether
            int y;
            for(y = 63; !world.getBlockAt(x, y + 1, z).isEmpty(); ++y) {}

            Material type = world.getBlockAt(x, y, z).getType();
            return type != Material.BEDROCK && (type != Material.AIR && LegacyUtil173.Block_o(type));
        }
    }
}

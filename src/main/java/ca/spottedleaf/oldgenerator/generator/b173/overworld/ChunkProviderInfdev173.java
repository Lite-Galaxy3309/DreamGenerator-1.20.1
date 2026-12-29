package ca.spottedleaf.oldgenerator.generator.b173.overworld;

import ca.spottedleaf.oldgenerator.generator.b173.BiomeBase173;
import ca.spottedleaf.oldgenerator.generator.b173.nether.WorldChunkManagerHell173;
import ca.spottedleaf.oldgenerator.util.BlockConstants;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator;
import java.util.Random;

/**
 * InfDev 20100227-1433 的地形。
 *
 * <p>这次是照着真实源码 {@code net.minecraft.game.world.ChunkProviderGenerate#provideChunk}
 * 重写的,不再是 Moderner Beta 的二手模型。算法是<strong>高度图驱动</strong>:
 * 每列算出一个高度 {@code h},然后从下往上填。</p>
 *
 * <h2>和真实源码逐项对齐的部分</h2>
 * <ul>
 *   <li>六条噪声 16 / 16 / 8 / 4 / 4 / 5,顺序按字段声明
 *       (noiseGen1..6 = primary / secondary / high / low / selector / detail)</li>
 *   <li>{@code base = (primary(x*32) - secondary(x*64)) / 512 / 4}</li>
 *   <li>{@code selector = noiseGen5(x/4, z/4)}、{@code detail = noiseGen6(x/8, z/8) / 8}</li>
 *   <li>{@code selector > 0} 走 {@code noiseGen3(x*0.25714284*2) * detail / 4},
 *       否则走 {@code noiseGen4(x*0.25714284) * detail}</li>
 *   <li>{@code h = (int)(base + 64 + added)},海平面 64</li>
 *   <li>{@code noiseGen5(x, z) < 0} 时 {@code h = h/2<<1},再看 {@code noiseGen5(x/5, z/5)} 决定 +1</li>
 *   <li>填充:边墙黑曜石 → 花(2%)→ 草 → 泥土 2 格 → 石头 → 水面以下灌水</li>
 *   <li>金字塔:每 1024 区域一座,顶面 {@code 127 - max(|dx|,|dz|)},只在空气/水上填砖</li>
 *   <li><b>完全没有基岩层</b> —— 原版就是这么写的;y &lt; 0 是岩浆</li>
 * </ul>
 *
 * <h2>刻意偏离原版的地方</h2>
 * <ol>
 *   <li><b>播种</b> —— 原版是 {@code new NoiseGeneratorOctaves(n)} 内部各自 {@code new Random()},
 *       根本没用世界种子,所以每次开游戏地形都不一样。现代 MC 要求区块生成可复现,这里必须播种。</li>
 *   <li><b>花</b> —— 原版用全局 {@code Math.random()},同样不可复现;这里换成按区块播种的随机。</li>
 *   <li><b>区域索引</b> —— 原版是 {@code x / 1024}(向零截断),只在“世界没有负坐标”的当年成立。
 *       负半轴会把区域算回 0,导致一座金字塔都生成不出来。这里用 {@link Math#floorDiv}。</li>
 *   <li><b>洞穴与装饰</b> —— 20100227 这个版本只有地形,没有洞穴、矿、树、地牢、湖。
 *       这里保留父类(b173)的洞穴和装饰,否则世界没法玩。想要纯粹版把
 *       {@code generateUnpopulatedChunkData}/{@code populateChunk} 也覆盖成空实现即可。</li>
 * </ol>
 *
 * <h2>群系</h2>
 * <p>InfDev 20100227 没有群系概念。这里把群系来源固定成“平原、温度 0.8、降雨 0.4”,
 * 所以群系颜色统一、不会长树(平原那一支的树数被减成负数)、也不会下雪。</p>
 */
public final class ChunkProviderInfdev173 extends ChunkProviderGenerate173 {

    public static final int INFDEV_SEA_LEVEL = InfdevHeightmap173.SEA_LEVEL;

    private static final int WORLD_TOP_Y = 128;

    /** 每 1024×1024 方块一座金字塔。 */
    private static final int PYRAMID_REGION_SIZE = 1024;

    private static final BlockData BRICKS = Material.BRICKS.createBlockData();
    private static final BlockData OBSIDIAN = Material.OBSIDIAN.createBlockData();

    private final InfdevHeightmap173 heightmap;

    private final boolean usePyramid;
    private final boolean useWall;

    private final Random pyramidRandom;
    private final Random decorRandom;

    public ChunkProviderInfdev173(final World world, final long seed) {
        this(world, seed, true, true);
    }

    public ChunkProviderInfdev173(final World world, final long seed, final boolean usePyramid, final boolean useWall) {
        super(world, seed);

        this.heightmap = new InfdevHeightmap173(seed);
        this.usePyramid = usePyramid;
        this.useWall = useWall;

        this.pyramidRandom = new Random(seed);
        this.decorRandom = new Random(seed);

        // 固定群系:温度 0.8 也顺便让雪层噪声高于 0.5,不会下雪。
        this.worldChunkManager = new WorldChunkManagerHell173(BiomeBase173.PLAINS, 0.8D, 0.4D);
    }

    @Override
    public void generateBareTerrain(final int chunkX, final int chunkZ, final ChunkGenerator.ChunkData chunkData,
                                    final BiomeBase173[] biomeCache, final double[] temperatures) {
        // 原版 getBlockAt 对 y < 0 直接返回 lavaStill。1.20.1 的世界向下延伸到 -64,
        // 所以把这一段铺成岩浆,等价于当年“挖到底就是岩浆”。
        final int minY = chunkData.getMinHeight();
        if (minY < 0) {
            chunkData.setRegion(0, minY, 0, 16, 0, 16, BlockConstants.SOURCE_LAVA);
        }

        final double[] scratch = new double[1];
        final int[] heightmap = this.sampleHeightmapChunk(scratch, chunkX, chunkZ);

        final int startX = chunkX << 4;
        final int startZ = chunkZ << 4;

        this.decorRandom.setSeed((long) chunkX * 341873128712L + (long) chunkZ * 132897987541L);

        for (int localX = 0; localX < 16; ++localX) {
            final int x = startX + localX;
            final int regionX = Math.floorDiv(x, PYRAMID_REGION_SIZE);

            for (int localZ = 0; localZ < 16; ++localZ) {
                final int z = startZ + localZ;
                final int regionZ = Math.floorDiv(z, PYRAMID_REGION_SIZE);
                final int height = heightmap[localX * 16 + localZ];

                // 金字塔高度整列相同。原版把它放在 y 循环里、靠 setSeed 保证每次一样,
                // 重复算了 128 次;提到列外层结果完全一致。
                final int pyramidTop = this.usePyramid
                        ? this.pyramidTop(regionX, regionZ, x, z, height)
                        : Integer.MIN_VALUE;

                final boolean wallColumn = this.useWall && (x == 0 || z == 0);

                for (int y = 0; y < WORLD_TOP_Y; ++y) {
                    BlockData block;

                    if (wallColumn && y <= height + 2) {
                        block = OBSIDIAN;
                    } else if (y == height + 1 && height >= INFDEV_SEA_LEVEL
                            && this.decorRandom.nextDouble() < 0.02D) {
                        block = BlockConstants.DANDELION;
                    } else if (y == height && height >= INFDEV_SEA_LEVEL) {
                        block = BlockConstants.GRASS_BLOCK;
                    } else if (y <= height - 2) {
                        block = BlockConstants.STONE;
                    } else if (y <= height) {
                        block = BlockConstants.DIRT;
                    } else if (y <= INFDEV_SEA_LEVEL) {
                        block = BlockConstants.SOURCE_WATER;
                    } else {
                        block = BlockConstants.AIR;
                    }

                    if (this.usePyramid && y <= pyramidTop
                            && (block == BlockConstants.AIR || block == BlockConstants.SOURCE_WATER)) {
                        block = BRICKS;
                    }

                    if (block != BlockConstants.AIR) {
                        chunkData.setBlock(localX, y, localZ, block);
                    }
                }
            }
        }
    }

    /**
     * 表层已经在 {@link #generateBareTerrain} 里一次做完,这里必须空实现,
     * 否则父类的生物群系表层会盖掉 InfDev 的泥土/草方块分层。
     */
    @Override
    public void generateBiomeTerrain(final int chunkX, final int chunkZ, final ChunkGenerator.ChunkData chunkData,
                                     final BiomeBase173[] biomeCache) {
    }

    /**
     * 金字塔顶面的 y。
     *
     * <p>原版在 y 循环内部靠 {@code rand.setSeed(regionX + regionZ * 13871)} 保证结果一致,
     * 这里提取出来用独立的 {@link #pyramidRandom},不影响别的随机流。</p>
     *
     * <p>区域索引用 {@link Math#floorDiv}:原版的 {@code x / 1024} 是向零截断,
     * 负方向会自相矛盾(区域 -1 的底座落在 -896..-385,但那段坐标反算回去又是区域 0),
     * 结果负半轴一座金字塔都没有。这在只有正坐标的 2010 年不是问题,现在得修。</p>
     */
    private int pyramidTop(final int regionX, final int regionZ, final int x, final int z, final int height) {
        this.pyramidRandom.setSeed(regionX + regionZ * 13871);

        int baseX = regionX * PYRAMID_REGION_SIZE + PYRAMID_REGION_SIZE / 8
                + this.pyramidRandom.nextInt(PYRAMID_REGION_SIZE / 2);
        int baseZ = regionZ * PYRAMID_REGION_SIZE + PYRAMID_REGION_SIZE / 8
                + this.pyramidRandom.nextInt(PYRAMID_REGION_SIZE / 2);

        baseX = Math.abs(x - baseX);
        baseZ = Math.abs(z - baseZ);

        final int distance = Math.max(baseX, baseZ);
        int top = 127 - distance;
        if (top == 255) {
            top = 1;
        }
        return Math.max(top, height);
    }

    private int[] sampleHeightmapChunk(final double[] scratch, final int chunkX, final int chunkZ) {
        final int[] heightmap = new int[256];
        final int startX = chunkX << 4;
        final int startZ = chunkZ << 4;

        int index = 0;
        for (int x = startX; x < startX + 16; ++x) {
            for (int z = startZ; z < startZ + 16; ++z) {
                heightmap[index++] = this.heightmap.sample(scratch, x, z);
            }
        }

        return heightmap;
    }
}

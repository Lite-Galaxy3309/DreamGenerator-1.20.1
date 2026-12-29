package ca.spottedleaf.oldgenerator.generator.b173.overworld;

import ca.spottedleaf.oldgenerator.generator.b173.WorldChunkManagerAlphaWinter173;
import ca.spottedleaf.oldgenerator.util.BlockConstants;
import ca.spottedleaf.oldgenerator.world.BlockAccess;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * Alpha v1.0.4「冬天模式」。
 *
 * <h2>源码依据</h2>
 * <p>{@code Alpha 1.0.4/src/net/minecraft/src/ChunkProviderGenerate.java} 第 78 行:</p>
 * <pre>
 * if (y &lt; seaLevel) {                                  // 本来是水
 *     if (this.worldObj.snowCovered &amp;&amp; y &gt;= seaLevel - 1) {  // 水面顶层
 *         block = Block.ice;
 *     } else {
 *         block = Block.waterStill;
 *     }
 * }
 * </pre>
 * <p>也就是说<b>只有海平面最上面那一层(y=63)是冰</b>,水下依然是水。
 * 早期的实现是"从顶往下找第一格水就冻",那会把高山湖面也一起冻上,原版不会。</p>
 *
 * <h2>三条特征分别由谁负责</h2>
 * <ul>
 *   <li>暴露在雪中的方块盖雪 —— {@link WorldChunkManagerAlphaWinter173} 把雪层噪声压成 0</li>
 *   <li>水结冰 —— 本类的 {@link #freezeSeaSurface}</li>
 *   <li>持续降雪 —— 原版是客户端渲染器看 {@code snowCovered} 直接画雪
 *       ({@code EntityRenderer:388}),服务端改不到;这里靠 SkyLands 给该世界常驻 storm + 冷群系逼近</li>
 * </ul>
 *
 * <p>地形与 {@link ChunkProviderAlpha173}(也就是 b173)完全一样 —— 1.0.4 的冬天模式
 * 只换表层和天气,不重做地形。</p>
 */
public final class ChunkProviderAlphaWinter173 extends ChunkProviderAlpha173 {

    /** 海平面。1.0.4 的 {@code var5 = 64},所以冰面在 y = 63。 */
    private static final int SEA_LEVEL = 64;

    public ChunkProviderAlphaWinter173(final World world, final long seed) {
        super(world, seed);
        this.worldChunkManager = new WorldChunkManagerAlphaWinter173(world);
    }

    @Override
    public void populateChunk(final BlockAccess blockAccess, final int chunkX, final int chunkZ) {
        // 先跑父类:树、矿、湖、雪层都在那儿放,冰要盖在最终的地表水上。
        super.populateChunk(blockAccess, chunkX, chunkZ);
        freezeSeaSurface(blockAccess, chunkX, chunkZ);
    }

    /**
     * 把海平面最上面那一层(y = 63)水冻成冰。
     *
     * <p>对应 1.0.4 在地形填充阶段的处理。只动这一层,所以水下依然是水 ——
     * 冰面下可以游泳,也可以挖开取水。湖泊(WorldGenLakes)的水面如果在别的 y,
     * 原版也不会冻,这里同样不冻。</p>
     */
    private static void freezeSeaSurface(final BlockAccess blockAccess, final int chunkX, final int chunkZ) {
        final int surfaceY = SEA_LEVEL - 1;
        if (surfaceY < blockAccess.getMinHeight() || surfaceY > blockAccess.getMaxHeight()) {
            return;
        }

        final int startX = chunkX << 4;
        final int startZ = chunkZ << 4;

        for (int x = startX; x < startX + 16; ++x) {
            for (int z = startZ; z < startZ + 16; ++z) {
                if (blockAccess.getType(x, surfaceY, z) == Material.WATER) {
                    blockAccess.setBlockData(x, surfaceY, z, BlockConstants.ICE, false);
                }
            }
        }
    }
}

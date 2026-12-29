package ca.spottedleaf.oldgenerator.generator.b173;

import org.bukkit.World;
import java.util.Arrays;

/**
 * Alpha v1.0.4「冬天模式」的群系与雪层来源。
 *
 * <p>1.0.4 的冬天模式是<b>世界类型</b>({@code level.dat} 的 {@code SnowCovered=1},
 * 新世界 25% 概率),三条特征:持续降雪、暴露在雪中的方块盖雪、暴露在雪中的水结冰。</p>
 *
 * <p><b>注意</b>:1.0.4 还没有群系(1.2.0 才加),所以这里选群系纯粹是现代表现层的需要 ——
 * 现代要让雪粒子下落,群系温度必须够冷。这里按湿度分雪原/雪林两种,只是为了地貌不那么单调,
 * 没有源码依据。</p>
 *
 * <h2>雪层</h2>
 * <p>1.0.4 的雪层是 {@code if (worldObj.snowCovered)} 之后<b>无条件</b>铺的
 * ({@code ChunkProviderGenerate} 第 615 行),不查任何噪声。父类的 snow pass 带一个
 * {@code noise - (y-64)/64*0.3 < 0.5} 的判定,所以这里把噪声压成 0 让它处处成立 ——
 * 效果和原版的无条件铺等价。</p>
 *
 * <p>结冰不在这里,见 {@code ChunkProviderAlphaWinter173}。</p>
 */
public final class WorldChunkManagerAlphaWinter173 extends WorldChunkManager173 {

    /** 雨量高于这个值给雪林,否则给雪原。 */
    private static final double TAIGA_RAIN_THRESHOLD = 0.5D;

    public WorldChunkManagerAlphaWinter173(final World world) {
        super(world);
    }

    @Override
    public BiomeBase173[] getBiomeNoise(final BiomeBase173[] into, final int startX, final int startZ,
                                        final int sizeX, final int sizeZ) {
        final BiomeBase173[] result = super.getBiomeNoise(into, startX, startZ, sizeX, sizeZ);

        final int count = Math.min(sizeX * sizeZ, result.length);
        for (int i = 0; i < count; ++i) {
            result[i] = this.rain[i] > TAIGA_RAIN_THRESHOLD ? BiomeBase173.TAIGA : BiomeBase173.TUNDRA;
        }

        return result;
    }

    @Override
    public double[] createNoise(final double[] into, final int startX, final int startZ,
                                final int sizeX, final int sizeZ) {
        final double[] result = super.createNoise(into, startX, startZ, sizeX, sizeZ);
        Arrays.fill(result, 0.0D);
        return result;
    }
}

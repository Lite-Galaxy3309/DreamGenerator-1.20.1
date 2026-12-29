package ca.spottedleaf.oldgenerator.generator.b173.overworld;

import ca.spottedleaf.oldgenerator.generator.b173.noise.NoiseGeneratorOctaves173;
import java.util.Random;

/**
 * InfDev 227 的单列高度算法,纯数学、不依赖 Bukkit。
 *
 * <p>单独拆出来是为了能离线跑探针验证高度分布 —— {@code ChunkProviderInfdev173} 本身
 * 要 {@code World} 和 {@code ChunkData} 才能构造,离线跑不了。</p>
 *
 * <p>公式逐行对应 Moderner Beta 的 {@code ChunkProviderInfdev227#sampleHeightmap}(MIT),
 * 噪声实现换成本代码库的经典 Beta perlin,原因见 {@code ChunkProviderInfdev173} 的类注释。</p>
 */
public final class InfdevHeightmap173 {

    /** InfDev 227 的海平面。 */
    public static final int SEA_LEVEL = 64;

    /** 参考实现里的 {@code 3.888889f} 魔数(≈ 684.412 / 176)。 */
    private static final double DETAIL_SCALE = 3.888889D;

    private final NoiseGeneratorOctaves173 primaryOctaveNoise;
    private final NoiseGeneratorOctaves173 secondaryOctaveNoise;
    private final NoiseGeneratorOctaves173 highOctaveNoise;
    private final NoiseGeneratorOctaves173 lowOctaveNoise;
    private final NoiseGeneratorOctaves173 selectorOctaveNoise;
    private final NoiseGeneratorOctaves173 detailOctaveNoise;

    public InfdevHeightmap173(final long seed) {
        // 随机流顺序必须和参考实现一致:primary, secondary, high, low, selector, detail, forest。
        // forest 这一条本实现不用(群系交给父类的 WorldChunkManager173),但必须照样建出来,
        // 否则后面所有通道的置换表都会错位 —— 这一点很容易在重构时被误删。
        final Random noises = new Random(seed);
        this.primaryOctaveNoise = new NoiseGeneratorOctaves173(noises, 16);
        this.secondaryOctaveNoise = new NoiseGeneratorOctaves173(noises, 16);
        this.highOctaveNoise = new NoiseGeneratorOctaves173(noises, 8);
        this.lowOctaveNoise = new NoiseGeneratorOctaves173(noises, 4);
        this.selectorOctaveNoise = new NoiseGeneratorOctaves173(noises, 4);
        this.detailOctaveNoise = new NoiseGeneratorOctaves173(noises, 5);
    }

    /**
     * 算出该列最高实心方块的 y。
     *
     * @param scratch 长度 1 的复用缓冲,避免每列都分配数组
     * @return 高度,可能超出 0..127,由填充循环自然截断
     */
    public int sample(final double[] scratch, final int x, final int z) {
        final double primary = sample3D(this.primaryOctaveNoise, scratch, x * 32.0D, 0.0D, z * 32.0D);
        final double secondary = sample3D(this.secondaryOctaveNoise, scratch, x * 64.0D, 0.0D, z * 64.0D);
        final float baseHeight = (float) ((primary - secondary) / 512.0D / 4.0D);

        final float selector = (float) this.selectorOctaveNoise.generateNoiseForCoordinate(x / 4.0D, z / 4.0D);
        final float detail = (float) this.detailOctaveNoise.generateNoiseForCoordinate(x / 8.0D, z / 8.0D) / 8.0F;

        final float addedHeight;
        if (selector > 0.0F) {
            addedHeight = (float) (this.highOctaveNoise.generateNoiseForCoordinate(
                    x / DETAIL_SCALE * 2.0D, z / DETAIL_SCALE * 2.0D) * detail / 4.0D);
        } else {
            addedHeight = (float) (this.lowOctaveNoise.generateNoiseForCoordinate(
                    x / DETAIL_SCALE, z / DETAIL_SCALE) * detail);
        }

        int heightValue = (int) (baseHeight + SEA_LEVEL + addedHeight);

        if ((float) this.selectorOctaveNoise.generateNoiseForCoordinate(x, z) < 0.0F) {
            // 参考实现用的是整型运算:x / 2 << 1 与 x / 5 都是 int 除法,不要改成浮点。
            heightValue = heightValue / 2 << 1;
            if ((float) this.selectorOctaveNoise.generateNoiseForCoordinate(x / 5, z / 5) < 0.0F) {
                ++heightValue;
            }
        }

        return heightValue;
    }

    private static double sample3D(final NoiseGeneratorOctaves173 noise, final double[] scratch,
                                   final double x, final double y, final double z) {
        noise.generateNoise(scratch, x, y, z, 1, 1, 1, 1.0D, 1.0D, 1.0D);
        return scratch[0];
    }
}

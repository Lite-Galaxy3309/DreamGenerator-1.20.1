package ca.spottedleaf.oldgenerator.generator.b173.overworld;

import org.bukkit.World;

/**
 * Alpha 1.2.3_02 的主世界地形。
 *
 * <h2>重要结论:它和 Beta 1.7.3 是同一套地形代码</h2>
 * <p>对照真实源码 {@code Alpha 1.2.3_02/src/net/minecraft/src/ChunkProviderGenerate.java}
 * 逐行核过,这个版本的地形算法和 b173 <b>完全一致</b>:</p>
 * <ul>
 *   <li>构造器八条噪声:16 / 16 / 8 / 4 / 4 / 10 / 16 / 8 —— 顺序也一致</li>
 *   <li>{@code generateTerrain} 的 4 / 64 / 17 网格</li>
 *   <li>温度 + 湿度对密度场的压缩({@code var21..var27} 那一段)</li>
 *   <li>深度噪声的 {@code var29 = noise5/8000} 及其正负分支</li>
 *   <li>中心线 {@code var31 = lenY/2 + var29*4}、
 *       {@code var36 = (y - var31)*12/density}、且 {@code var36 < 0} 时乘 4</li>
 *   <li>顶部 4 格向 {@code -10} 收拢</li>
 * </ul>
 *
 * <h2>之前错在哪</h2>
 * <p>这个类原先把深度噪声缩放改成了 {@code 100},依据是 Moderner Beta 的
 * {@code NoiseScale.ALPHA.depthNoiseX/Z}。但 1.2.3_02 源码第 208 行写的就是
 * <b>{@code 200.0D}</b>,和 b173 一样 —— 那个 100 是别的 Alpha 版本的,不该套到 1.2.3_02 上。</p>
 *
 * <p>所以现在不再覆盖任何常量。这个类保留下来只作为<b>时代标记</b>,
 * 同时也是 {@link ChunkProviderAlphaWinter173} 的基类。</p>
 *
 * <p>两个版本在观感上的差别主要来自<b>表层</b>(沙滩、雪线)和<b>装饰</b>(树木、花),
 * 不是地形噪声本身。</p>
 */
public class ChunkProviderAlpha173 extends ChunkProviderGenerate173 {

    public ChunkProviderAlpha173(final World world, final long seed) {
        super(world, seed);
        // Alpha 1.2.3_02 的 replaceBlocksForBiome 把砂砾噪声的 X/Z 传反了:
        //   func_807_a(..., (var2 * 16), 109.0134D, (var1 * 16), ...)
        // Beta 1.7.3 同一行是不交叉的。这处差异会让砂砾斑块沿对角线镜像。
        this.swapGravelNoise = true;
    }
}

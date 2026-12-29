# DreamGenerator 1.20.1（OldGenerator）

适用于 Paper 1.20.1 的旧版世界生成插件，基于 Spottedleaf 的 OldGenerator，将 Beta 1.7.3、Alpha、InfDev 与天域地形带回现代 Minecraft。

生成器注册名称为 **OldGenerator**，在 `bukkit.yml` 或世界管理插件中按以下 id 使用。

## 生成器

| 生成器 id | 地形 |
|---|---|
| `b173` | Beta 1.7.3 主世界 |
| `sb173` | Beta 1.7.3 天域浮空岛 |
| `alpha` | Alpha 1.2.3_02 主世界 |
| `alpha_winter` | Alpha 1.1.x 雪世界 |
| `infdev` | InfDev 20100227 高度图地形 |

月球生成不在本插件内。需要月球维度时请使用 [MoonDream](https://github.com/Lite-Galaxy3309/MoonDream-1.20.1-Web)，在独立世界 `moon` 中生成月面地形。

## 运行环境与安装

| 项目 | 要求 |
|---|---|
| 服务端 | Paper 1.20.1（`api-version: 1.20`） |
| Java | 17+ |
| 前置插件 | 无 |

将 `DreamGenerator-1.20.1.jar` 放入 `plugins/` 并重启服务器，使用 `load: STARTUP` 注册生成器。

在 `bukkit.yml` 中配置：

```yaml
worlds:
  beta:
    generator: OldGenerator:b173
  skylands:
    generator: OldGenerator:sb173
  alpha:
    generator: OldGenerator:alpha
  winter:
    generator: OldGenerator:alpha_winter
  infdev:
    generator: OldGenerator:infdev
```

其他生成器 id 会记录警告并使用原版生成器。可与 [SkyLands](https://github.com/Lite-Galaxy3309/SkyLands-1.20.1) 搭配，由后者创建梦境世界。

## 生成效果

种子 `worstseedever` 的对比截图：

![Beta 1.7.3 主世界](assests/AS4aeoK.png)
![Beta 1.7.3 下界](assests/7lOgLRC.png)
![OldGenerator 主世界](assests/0ycd5K0.png)
![OldGenerator 下界](assests/u5OTgPZ.png)

## 与 Beta 1.7.3 的差异

- 沙与沙砾的方块物理不模拟，地牢中的沙不会立即塌落。
- 大多数区块地形一致，但装饰物触发顺序不同可能产生细微差异。
- 下界火焰、萤石与岩浆位置不复现；插件为下界孵块设置了区块种子，使结果在多次生成之间保持一致。

## 构建

```bash
mvn clean package
```

产物为 `target/DreamGenerator-1.20.1.jar`。

## 许可与参考项目

- 基于 Spottedleaf 的 **OldGenerator**，并参考 Barteks2x 的 [173generator](https://github.com/Barteks2x/173generator)。
- 世界生成代码来自 Mojang 服务端反编译源码，版权归 Mojang AB；原始参考见 [Bukkit/mc-dev](https://github.com/Bukkit/mc-dev)。
- 其余代码以 MIT License 发布，详见 [LICENSE.md](LICENSE.md)。

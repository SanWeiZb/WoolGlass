# WoolGlass 玻璃羊毛

Minecraft **1.8.9** · Forge · 客户端模组

![新版染色玻璃贴图预览](docs/preview.png)

**把 1.8.9 的所有羊毛方块变成对应颜色的半透明“新版玻璃”**：保留 16 种颜色、配方、掉落、碰撞、羊毛方块 ID 和名称；可以隔着羊毛看到后面的方块。贴图为本项目原创绘制的像素画（由 `tools/generate_textures.py` 程序化生成，不含 Mojang 素材）。

> **AI 声明**：玩法设计与需求由人类（SanWeiZb）决定，代码、贴图、文档由 AI（DeepSeek Harness）编写；人类负责提供运行环境和测试反馈。

> 为什么不是纯材质包？
>
> 1.8.9 的渲染层（`EnumWorldBlockLayer`）和面剔除逻辑由方块类决定，而不是由 blockstate/模型/资源包决定。原版羊毛是 `BlockColored(Material.cloth)`，固定在 SOLID 渲染层；只替换贴图的话，透明像素不会正常进行半透明混合，也无法让后面的方块面重新渲染。因此本需求必须用一个小 mod 修改羊毛方块的渲染属性；本模组就是这些改动的封装。

## 实际效果

- 16 色**羊毛方块**全部使用对应的新版染色玻璃贴图，并以半透明渲染层绘制
- 不改变羊毛的注册名 `minecraft:wool`、16 色元数据、合成配方、掉落物、碰撞箱、音效
- **地毯不受影响**：只覆盖 16 个羊毛方块模型，它们改用模组自己的新贴图；地毯仍在用原版 `wool_colored_*` 贴图
- 羊毛原本的光照阻挡保留（`lightOpacity = 255`），不会像玻璃那样把光透进屋里

## 安装

1. 需要 **Minecraft 1.8.9 + Forge**（已在 11.15.1.2318 上测试）。
2. 把 [`dist/WoolGlass-1.0.0.jar`](dist/WoolGlass-1.0.0.jar) 放进**客户端**对应实例的 `mods` 文件夹。
   - 模组标记为 `clientSideOnly`，设计为只需要客户端安装；没有在真实多人服务器上做联机实测。
   - 使用 PCL2 / HMCL 的版本隔离时，`mods` 可能在 `.minecraft/versions/<版本名>/mods` 或启动器设置的隔离目录里。
   - **不要**安装 `-sources.jar`。
3. 启动游戏。模组在启动时会自动替换羊毛方块的渲染实现并把新贴图接上，不需要额外资源包。

可以在创造模式物品栏查看 16 色羊毛的新外观，或在单机世界中放几块羊毛观察透过效果。

## 实现方式（给想改代码的人）

- `com.mcmod.woolglass.core.WoolGlassCore` 是 FML 1.8.9 coremod 入口，在 `mods` 文件夹里通过 jar 清单的 `FMLCorePlugin` 属性自动发现。
- `WoolBlockTransformer` 在 `net.minecraft.block.Block.registerBlocks()` 执行前，把“注册名为 `wool` 的方块”的构造从 `new BlockColored(Material.cloth)` 改成 `new BlockGlassWool(Material.cloth)`。它通过字符串 `"wool"` 后面的 `NEW` 指令定位，不依赖混淆环境中的方法名。
- `BlockGlassWool` 继承 `BlockColored`，仅覆盖渲染相关属性：
  - `getBlockLayer()` → `TRANSLUCENT`
  - `isOpaqueCube()` → `false`；`isTranslucent()` → `true`
  - `shouldSideBeRendered()` 采用和染色玻璃相同的边界剔除逻辑（相同颜色的相邻羊毛无缝，不同颜色显示边界）
  - `getAmbientOcclusionLightValue()` → `1.0F`
  - 保持 `isFullBlock()` 为 `true`、`lightOpacity = 255`，尽量减少对玩法的改动
- 16 个新版贴图放在 `assets/woolglass/textures/blocks/*_glass_wool.png`，并覆盖 `assets/minecraft/models/block/*_wool.json` 让羊毛使用它们。

### 构造的 jar 内容

`WoolGlass-1.0.0.jar` 约 18 KB，包含：

- 4 个类（coremod 入口/转换器、羊毛方块、模组入口）
- 16 张新版玻璃贴图
- 16 个羊毛模型覆盖 JSON
- `mcmod.info`、`pack.mcmeta`

## 已知限制与副作用

- 为了让原版的相邻面剔除、区块遮挡和光照正确识别羊毛，模组的羊毛方块必须在游戏逻辑里呈现为“非不透明方块”：
  - 羊毛的光照阻挡已恢复为原版值（255），所以不会出现“采光变好”的问题。
  - 少数**直接调用 `isOpaqueCube()`** 的原版逻辑会变化，例如雪层不能直接放在安装了本模组的单机世界/服务端的羊毛上；红石矿石、熔岩的粒子位置也可能有细微变化。
- 只改了**羊毛方块**，没有改地毯、床和绵羊实体。
- 未测试 OptiFine 和其他同样修改 `Block`/`BlockColored` 的 coremod；如果遇到冲突，请先单独测试本模组。
- 贴图为本项目原创绘制（AI 生成），不包含 Mojang 的素材；想微调观感可以改 `tools/generate_textures.py` 里的颜色与透明度后重新生成。

## 构建

环境：**JDK 8**、Gradle Wrapper 4.9、ForgeGradle 2.1、MCP `stable_20`（和 Minecraft 1.8.9 匹配的旧工具链）。

```powershell
.\gradlew.bat clean build
```

> 重要：请使用 `clean build`。ForgeGradle 2.1 在增量构建时有时会留下未重新混淆（仍是 MCP 方法名）的 jar；这种 jar 放进正式游戏会报 `NoSuchMethodError`。本仓库的 `dist/` 是用 clean build 生成的。

依赖已缓存时可以离线构建（路径换成你自己的）：

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk8'
$env:GRADLE_USER_HOME = 'C:\path\to\gradle-home'
.\gradlew.bat clean build --offline --no-daemon
```

开发环境运行客户端时，coremod 需要通过 JVM 参数加载（正式游戏由 jar 清单加载）：

```powershell
$env:JAVA_TOOL_OPTIONS = '-Dfml.coreMods.load=com.mcmod.woolglass.core.WoolGlassCore'
.\gradlew.bat runClient
```

### 贴图生成

16 张贴图由 `tools/generate_textures.py` 程序化绘制（16x16 像素画），不需要任何游戏文件。需要 Pillow：

```powershell
python tools/generate_textures.py
```

脚本会同时重写 `docs/preview.png`。颜色表在脚本顶部的 `COLORS`，透明度参数在 `BORDER_ALPHA` 等几个常量里，想调深浅直接改。

### 目录结构

```
WoolGlass/
├─ build.gradle                       ForgeGradle 2.1 配置
├─ gradle/ Gradle wrapper 4.9
├─ src/main/java/com/mcmod/woolglass/
│  ├─ WoolGlassMod.java                @Mod 入口
│  ├─ block/BlockGlassWool.java        半透明羊毛方块实现
│  ├─ core/WoolGlassCore.java          FMLCorePlugin
│  └─ core/WoolBlockTransformer.java   替换 wool 方块构造的 ASM 转换器
├─ src/main/resources/
│  ├─ assets/woolglass/textures/blocks/  16 张新版玻璃贴图
│  ├─ assets/minecraft/models/block/     16 个羊毛模型覆盖
│  ├─ mcmod.info
│  └─ pack.mcmeta
├─ docs/preview.png
├─ tools/generate_textures.py
└─ dist/WoolGlass-1.0.0.jar
```

## 验证情况

- 开发客户端：coremod 输出 `[WoolGlass] Patched method registerBlocks()V in Block.`，随后 `BlockGlassWool` 被实例化；模型/贴图加载无报错。
- 正式 Forge 1.8.9 客户端（使用真实 Forge 库、临时游戏目录）：日志确认 coremod 加载、方块替换成功（`Wool block is now rendered as translucent stained glass (com.mcmod.woolglass.block.BlockGlassWool).`），无缺失模型/贴图错误。
- 未做自动化的游戏内画面截图/逐块视觉检查；建议进游戏放几块羊毛确认观感。若发现某个版本渲染异常，请把 Forge 版本、是否装有 OptiFine/其他 coremod 以及日志发给我。

## 版权

本项目保留所有权利，详见 [LICENSE](LICENSE)。未经许可不得复制、修改或再分发；下载后在自己游戏里游玩不受限制。

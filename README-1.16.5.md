# Sable 1.16.5 Forge 移植版

> **项目状态：未完成（Work In Progress）**
>
> 本仓库是 [Sable](https://github.com/ryanhcode/sable) 向 **Minecraft 1.16.5 Forge** 的移植工作副本。
> 当前只能保证"能编译、能打包、主链路代码已就位"，**实机运行验证尚未闭环**，
> 存在大量未移植/被暂时排除的子系统。**请勿用于正式整合包或生产环境**，
> 也请不要把这里的构建产物当作可用版本分发。

---

## 这是什么

Sable 是一个**侵入式（intrusive）Minecraft 库模组**，实现了称为 **sub-level（子世界）** 的机制：

- 子世界中包含**真实的原版区块、实体、方块实体**；
- 这些内容存在于世界中一个**独立、可动态移动和旋转的位置与姿态**上；
- 目标是提供**可交互的移动方块结构**：整体装配后受物理引擎驱动下落、翻滚、碰撞，
  玩家与实体可以站在其上、与之交互；
- 由于大量使用 Mixin，与其他模组的兼容性需要额外工作，上游配套有 `sable-companion`。

上游的官方支持版本为 Minecraft 1.21.1（Fabric / NeoForge）。本仓库做的事情是：
把上游代码整体搬到 1.16.5 Forge 环境，逐文件适配 API 差异，并用 Rust 版
[Rapier3D](https://rapier.rs/) 物理引擎替换此前的空实现。

## 目标环境

| 项目 | 版本 |
|---|---|
| Minecraft | 1.16.5 |
| Forge | 36.2.42 |
| Java | 8 |
| Mixin / MixinExtras | Mixin 0.8.4 / MixinExtras 0.4.1（shade 并 relocate） |
| 物理引擎 | Rapier3D（JNI，natives 随包分发） |
| 模组版本 | 2.0.3（沿用上游版本号） |

## 目录结构

| 路径 | 说明 |
|---|---|
| `forge-1.16/` | **本次移植主体**：Minecraft 1.16.5 Forge 模块（源码、资源、构建脚本、独立 Gradle Wrapper） |
| `common/` | 上游 1.21.1 共享代码（移植时的参考源） |
| `fabric/`、`neoforge/` | 上游 1.21.1 平台实现（移植参考） |
| `sable_rapier/` | Rapier3D 的 Rust 源码与 Java JNI 桥接 |
| `docs/` | 移植设计文档与进度总结 |
| `wiki/` | 上游开发者文档 |

关键文档：

- [项目总结与进度](docs/项目总结与进度.md) —— 当前进度、已完成/未完成清单
- [Rapier 移植设计](docs/sable-rapier-port-design.md) —— 物理引擎移植方案

## 构建

```bash
cd forge-1.16

# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

产物：`forge-1.16/build/libs/sable-2.0.3.jar`（shadowJar + reobf，最终可用 jar）。

首次构建需要拉取 Forge/Minecraft 依赖，耗时较长。

## 当前进度

### 已完成

- 编译与打包链路打通，可产出可分发 jar；
- Rapier3D 物理真实接入（natives 随包，物理管线优先级高于静态兜底实现）；
- 子世界"装配 → 质心计算 → 边界重建 → 物理 → TCP 同步 → 原版渲染"主链路代码就位；
- 1.16.5 原版风格渲染器（`VanillaSubLevelRenderDispatcher`），单方块与多区块两类子世界均可编译；
- 按"逐目录排除、逐个恢复"的方式完成了大量 API 差异适配（见 `forge-1.16/build.gradle` 中的排除清单与恢复注释）。

### 进行中 / 待验证

- **实机验证未完成**：开发环境客户端在无 OpenGL 支持时无法创建窗口，
  服务端 userdev 启动存在 `IModFile.Type.GAMELIBRARY` 枚举缺失问题；
- 子世界逻辑坐标与渲染坐标、物理回写姿态之间的对齐仍在调试。

### 未完成（暂未纳入构建）

- **持久化**：子世界序列化与区域存储层被排除，目前基本只在内存中存在；
- **网络**：UDP 通道未移植，仅有 TCP 同步；
- **渲染增强**：fancy 渲染、水面遮挡、天空光阴影、动态着色/群系、Sodium 实现等；
- **物理扩展**：浮空方块（Floating Block）、反作用轮、数据驱动方块物理属性加载；
- **交互表现**：音效、粒子、相机相关 mixin；
- **模组兼容**：Create、Sodium、ShoulderSurfing 等兼容 mixin；
- **命令与界面**：`/sable storage`、`/sable spawn`、`/sable joint`、配置界面、Gizmo 调试界面。

> 完整的逐项清单请见 [项目总结与进度](docs/项目总结与进度.md)。

## 已知问题与排查

- 调试日志：运行目录下的 `.sable/debug.log`（追加写入，同时输出到 stdout），
  包含装配、质心、物理更新、同步、渲染等链路的关键数据；
- 若子世界"消失"，请先确认方块是否写入了 plot 而非主世界区块；
- 客户端不可见问题优先检查是否走了 `VANILLA` 渲染器以及逻辑/渲染坐标是否合理。

## 许可

本仓库内容继承上游授权：除非另有说明，均采用
[PolyForm Shield License 1.0.0](LICENSE.md)，版权归 RyanHCode 所有。
本移植分支仅用于学习与实验，请遵守原始许可条款。

## 致谢

上游作者与贡献者：RyanHCode、Eriksonn、Ocelot、Cyvack、BeeIsYou、KyanBirb、Cake、Rhyguy1，
以及 [Rapier](https://github.com/dimforge/rapier) 的维护者与贡献者。

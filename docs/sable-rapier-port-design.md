# Sable Rapier 物理引擎移植设计文档

## 目标
将 sable_rapier（Rust Rapier3D 物理引擎 JNI 桥接）从 1.21.1 NeoForge 移植到 1.16.5 Forge，使其替代当前的 StaticPhysicsPipeline 空实现。

## 验收标准
- MCP 客户端测试：进入世界后创建/装配子世界，观察其受重力影响下落。

## 技术方案

### 1. 总体策略
sable_rapier 的 **Rust  natives 与 Minecraft 版本无关**（纯 JNI ABI），可直接复用 sable-main 中已编译好的 `sable_rapier_binaries.zip.l4z`。仅需移植 **Java 桥接层** 的 import 映射和少量 API 适配。

### 2. Java 桥接层迁移
将 `sable-main/sable_rapier/src/main/java/` 下 14 个 Java 文件复制到 `forge-1.16/src/main/java/`，并执行系统性的 import 替换：

| 1.20+ Mojang 映射 | 1.16.5 MCP/SRG 映射 |
|---|---|
| `net.minecraft.server.level.ServerLevel` | `net.minecraft.world.server.ServerWorld` |
| `net.minecraft.core.BlockPos` | `net.minecraft.util.math.BlockPos` |
| `net.minecraft.core.SectionPos` | `net.minecraft.util.math.SectionPos` |
| `net.minecraft.core.Direction` | `net.minecraft.util.Direction` |
| `net.minecraft.world.level.block.state.BlockState` | `net.minecraft.block.BlockState` |
| `net.minecraft.world.level.chunk.LevelChunkSection` | `net.minecraft.world.chunk.ChunkSection` |
| `net.minecraft.world.level.chunk.LevelChunk` | `net.minecraft.world.chunk.Chunk` |
| `net.minecraft.world.phys.Vec3` | `net.minecraft.util.math.vector.Vector3d` |
| `net.minecraft.sounds.SoundSource` | `net.minecraft.util.SoundCategory` |
| `net.minecraft.CrashReport` | `net.minecraft.crash.CrashReport` |
| `net.minecraft.ReportedException` | `net.minecraft.crash.ReportedException` |
| `net.minecraft.Util` | `net.minecraft.util.Util` |
| `net.minecraft.world.level.block.Blocks` | `net.minecraft.block.Blocks` |
| `net.minecraft.world.level.block.SoundType` | `net.minecraft.block.SoundType` |
| `net.minecraft.core.particles.BlockParticleOption` | `net.minecraft.particles.BlockParticleData` |
| `net.minecraft.core.particles.ParticleTypes` | `net.minecraft.particles.ParticleTypes` |
| `net.minecraft.world.level.BlockGetter` | `net.minecraft.world.IBlockReader` |
| `net.minecraft.world.phys.shapes.VoxelShape` | `net.minecraft.util.math.shapes.VoxelShape` |

### 3. API 差异适配
- `LevelChunkSection.SECTION_SIZE` → hardcode `4096`
- `section.hasOnlyAir()` → `section.isEmpty()`（1.16.5）
- `BlockPos.MutableBlockPos` → `BlockPos.Mutable`
- `sectionPos.of(x,y,z)` → `new SectionPos(x, y, z)`（1.16.5 无静态工厂）
- `blockPos.offset(dx,dy,dz)` → `blockPos.move(dx, dy, dz)`（Mutable 上的方法）
- `blockPos.relative(dir)` → `blockPos.move(dir)` 或 `blockPos.offset(dir)`
- `Util.memoize(fn)` → 1.16.5 不存在，需手写缓存或检查是否存在
- `Util.getPlatform()` → 1.16.5 不存在，需手动检测 `System.getProperty("os.name")`
- `CrashReport.forThrowable(t, msg)` → `new CrashReport(msg, t)`
- `level.sendParticles(type, x,y,z, count, dx,dy,dz, speed)` → 检查参数签名
- `level.playSound(null, x,y,z, sound, category, vol, pitch)` → 1.16.5 签名：`playSound(@Nullable PlayerEntity player, double x, double y, double z, SoundEvent soundIn, SoundCategory category, float volume, float pitch)`

### 4. 资源文件迁移
- 复制 `sable-main/sable_rapier/src/main/resources/natives/sable_rapier/sable_rapier_binaries.zip.l4z` 到 `forge-1.16/src/main/resources/natives/sable_rapier/`

### 5. ServiceLoader 注册
修改 `forge-1.16/src/main/resources/META-INF/services/dev.ryanhcode.sable.api.physics.PhysicsPipelineProvider`：
- 添加 `dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipelineProvider`
- Rapier provider 使用 `@LoadPriority(1000)` 高于 Static(900)，确保被选中

### 6. build.gradle 排除规则调整
- 从 exclude 列表中移除 `dev/ryanhcode/sable/api/physics/object/**`
- 确保 `api/physics/` 下的 Box/Rope 物理对象类被编译

### 7. 依赖确认
- JOML 已作为 shade 依赖存在于 forge-1.16 构建中
- `LevelAccelerator`、`VoxelNeighborhoodState`、`SableCollisionContextImpl` 等依赖已在 1.16.5 中恢复
- LZ4（用于 natives zip 解压）需要确认是否在类路径上——`Rapier3D.loadLibrary()` 使用了 `LZ4FrameInputStream`

## 风险与缓解
| 风险 | 缓解措施 |
|---|---|
| LZ4 库不在 forge-1.16 类路径上 | 检查并添加 lz4-java 依赖，或改用标准 ZipInputStream |
| `Util.memoize` / `Util.getPlatform` 不存在 | 手写替代实现 |
| 1.16.5 ChunkSection API 与 1.21 差异大 | 用 `isEmpty()` 替代 `hasOnlyAir()`，hardcode SECTION_SIZE |
| natives 加载失败 | 确认 zip 中包含 Windows x86_64 dll |
| PhysicsPipelineProvider ServiceLoader 竞争 | Rapier 使用更高 LoadPriority(1000) |

## 实施步骤
1. 复制 14 个 Java 桥接文件到 forge-1.16 源码树
2. 执行批量 import 替换
3. 逐个文件处理 API 差异（编译错误驱动）
4. 复制 natives zip 到 resources
5. 修改 ServiceLoader 注册
6. 调整 build.gradle 排除规则
7. 编译并修复剩余错误
8. MCP 客户端测试

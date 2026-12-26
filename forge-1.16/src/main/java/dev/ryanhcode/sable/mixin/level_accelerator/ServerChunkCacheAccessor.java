package dev.ryanhcode.sable.mixin.level_accelerator;

import net.minecraft.world.server.ChunkHolder;
import net.minecraft.world.server.ChunkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// 1.16.5: getVisibleChunkIfPresent 在 1.17+ 中位于 ServerChunkCache，
// 但在 1.16.5 中该方法位于 ChunkManager（official 名 ChunkMap）。
// 已通过官方映射文件验证: client_mappings.txt 中
//   net.minecraft.server.level.ChunkMap -> zs:
//       getVisibleChunkIfPresent(long) -> b
// 目标类改为 ChunkManager
@Mixin(ChunkManager.class)
public interface ServerChunkCacheAccessor {

    @Invoker
    ChunkHolder invokeGetVisibleChunkIfPresent(long pos);

}

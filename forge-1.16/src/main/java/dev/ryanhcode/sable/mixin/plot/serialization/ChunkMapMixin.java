package dev.ryanhcode.sable.mixin.plot.serialization;

import com.mojang.datafixers.DataFixer;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.serialization.ChunkMapExtension;
import dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunkMap;
import net.minecraft.util.concurrent.ThreadTaskExecutor;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.IChunkLightProvider;
import net.minecraft.world.chunk.listener.IChunkStatusListener;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.template.TemplateManager;
import net.minecraft.world.server.ChunkHolder;
import net.minecraft.world.server.ChunkManager;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.DimensionSavedDataManager;
import net.minecraft.world.storage.SaveFormat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * 1.16.5 adaptation of the ChunkMap serialization mixin.
 * <p>
 * In 1.16.5 the chunk map is called {@link ChunkManager} and has no
 * {@code onFullChunkStatusChange} callback. We replace the unload queue with a
 * concurrent deque and expose a 1.16.5 style status callback for {@link ChunkHolderMixin}.
 */
@Mixin(ChunkManager.class)
public abstract class ChunkMapMixin implements ChunkMapExtension {

    @Mutable
    @Shadow(aliases = {"field_223181_A"})
    @Final
    private Queue<Runnable> unloadQueue;

    @Shadow(aliases = {"field_219255_i"})
    @Final
    private ServerWorld level;

    @Shadow(aliases = {"func_219219_b"})
    protected abstract ChunkHolder getVisibleChunkIfPresent(long chunkPos);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sable$init(final ServerWorld serverLevel,
                            final SaveFormat.LevelSave levelStorageAccess,
                            final DataFixer dataFixer,
                            final TemplateManager structureTemplateManager,
                            final Executor executor,
                            final ThreadTaskExecutor<Runnable> blockableEventLoop,
                            final IChunkLightProvider lightChunkGetter,
                            final ChunkGenerator chunkGenerator,
                            final IChunkStatusListener chunkProgressListener,
                            final Supplier<DimensionSavedDataManager> supplier,
                            final int viewDistance,
                            final boolean sync,
                            final CallbackInfo ci) {
        this.unloadQueue = new ConcurrentLinkedDeque<>();
    }

    @Override
    public ServerWorld sable$getLevel() {
        return this.level;
    }

    @Override
    public ChunkHolder sable$getVisibleChunk(final long chunkPos) {
        return this.getVisibleChunkIfPresent(chunkPos);
    }

    @Override
    public void sable$onFullChunkStatusChange(final ChunkPos chunkPos, final ChunkHolder.LocationType fullStatus) {
        final SubLevelContainer rawContainer = SubLevelContainer.getContainer(this.level);
        if (!(rawContainer instanceof ServerSubLevelContainer)) {
            return;
        }

        final ServerSubLevelContainer container = (ServerSubLevelContainer) rawContainer;
        if (container.inBounds(chunkPos)) {
            return;
        }

        final SubLevelHoldingChunkMap holdingChunkMap = container.getHoldingChunkMap();
        if (holdingChunkMap == null) {
            return;
        }

        holdingChunkMap.updateChunkStatus(chunkPos, fullStatus != ChunkHolder.LocationType.INACCESSIBLE);
    }
}

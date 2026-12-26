package dev.ryanhcode.sable.mixin.plot;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.platform.SablePlatform;
import dev.ryanhcode.sable.sublevel.storage.SubLevelOccupancySavedData;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * 1.16.5 adaptation:
 * - {@code shouldTickBlocksAt} doesn't exist in 1.16.5; all chunks tick by default,
 *   so plot chunks are always ticked without needing an injection.
 * - {@code isNaturalSpawningAllowed} doesn't exist in 1.16.5; spawning is controlled
 *   by {@code ChunkManager.noPlayersCloseForSpawning}, which is handled in ChunkMapMixin.
 */
@Mixin(ServerWorld.class)
public abstract class ServerLevelMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sable$init(final CallbackInfo ci) {
        final ServerWorld self = (ServerWorld) (Object) this;
        if (!SablePlatform.INSTANCE.isWrappedLevel(self)) {
            SubLevelOccupancySavedData.getOrLoad(self);
        }

        final ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(self);
        if (container != null) {
            container.initialize();
        }
    }

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("HEAD"))
    private void sable$tickPlotContainer(final BooleanSupplier booleanSupplier, final CallbackInfo ci) {
        final ServerWorld self = (ServerWorld) (Object) this;
        final ServerSubLevelContainer plotContainer = (ServerSubLevelContainer) SubLevelContainer.getContainer(self);
        if (plotContainer != null) {
            plotContainer.tick();
        }
    }

    // 1.16.5: shouldTickBlocksAt doesn't exist. In 1.16.5, all loaded chunks tick
    // by default, so plot chunks are always ticked. No injection needed.

    // 1.16.5: isNaturalSpawningAllowed doesn't exist. Spawning is controlled by
    // ChunkManager.noPlayersCloseForSpawning, handled in ChunkMapMixin.

    // 1.16.5: ServerWorld has no close() method. Cleanup is handled during save/unload.
}

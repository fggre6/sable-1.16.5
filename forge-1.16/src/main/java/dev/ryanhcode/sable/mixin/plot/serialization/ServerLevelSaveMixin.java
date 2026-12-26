package dev.ryanhcode.sable.mixin.plot.serialization;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.platform.SablePlatform;
import dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunkMap;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Saves the sub-level holding chunk map before the normal world save.
 * The 1.21 code injected into {@code ServerLevel#save} before {@code saveLevelData()};
 * in 1.16.5 {@link ServerWorld#save(IProgressUpdate, boolean, boolean)} is the equivalent entry point.
 */
@Mixin(ServerWorld.class)
public class ServerLevelSaveMixin {

    @Inject(method = "save", at = @At("HEAD"))
    private void sable$saveSubLevels(final IProgressUpdate progressListener,
                                     final boolean flush,
                                     final boolean skipIfUnchanged,
                                     final CallbackInfo ci) {
        final ServerWorld self = (ServerWorld) (Object) this;

        if (SablePlatform.INSTANCE.isWrappedLevel(self)) {
            return;
        }

        final SubLevelContainer rawContainer = SubLevelContainer.getContainer(self);
        if (!(rawContainer instanceof ServerSubLevelContainer)) {
            return;
        }

        final SubLevelHoldingChunkMap holdingChunkMap = ((ServerSubLevelContainer) rawContainer).getHoldingChunkMap();
        if (holdingChunkMap != null) {
            holdingChunkMap.saveAll();
        }
    }
}

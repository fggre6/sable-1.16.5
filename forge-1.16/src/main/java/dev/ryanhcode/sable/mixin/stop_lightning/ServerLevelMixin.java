package dev.ryanhcode.sable.mixin.stop_lightning;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Prevents lightning or skeleton traps from spawning inside plots to avoid inflating spawn rates
 */
@Mixin(ServerWorld.class)
public abstract class ServerLevelMixin {

    @WrapOperation(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/server/ServerWorld;isThundering()Z"))
    private boolean sable$preventLightningInPlot(final ServerWorld instance, final Operation<Boolean> original, @Local(argsOnly = true) final Chunk chunk) {
        final SubLevelContainer plotContainer = SubLevelContainer.getContainer(instance);
        if (plotContainer != null && plotContainer.inBounds(chunk.getPos().x, chunk.getPos().z)) {
            return false;
        }
        return original.call(instance);
    }
}

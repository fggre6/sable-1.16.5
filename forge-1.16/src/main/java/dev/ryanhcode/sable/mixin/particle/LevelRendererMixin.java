package dev.ryanhcode.sable.mixin.particle;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.vector.Vector3d;import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WorldRenderer.class)
public class LevelRendererMixin {

    @Shadow
    @Nullable
    private ClientWorld level;

    @Redirect(method = "addParticleInternal(Lnet/minecraft/particles/IParticleData;ZZDDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/vector/Vector3d;distanceToSqr(DDD)D"))
    private double sable$addParticleInternal(final Vector3d vec, final double x, final double y, final double z) {
        return Sable.HELPER.distanceSquaredWithSubLevels(this.level, vec, x, y, z);
    }

}
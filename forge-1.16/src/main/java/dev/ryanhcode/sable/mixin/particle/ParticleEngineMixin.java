package dev.ryanhcode.sable.mixin.particle;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.mixinterface.particle.ParticleExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.DiggingParticle;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Before ticking a particle, try and kick it from a {@link LevelPlot}
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Shadow public abstract void add(Particle particle);

    @Shadow protected ClientWorld level;

    @Inject(method = "add", at = @At("TAIL"))
    private void sable$onParticleAdd(final Particle particle, final CallbackInfo ci) {
        ((ParticleExtension) particle).sable$initialKickOut();
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;tick()V"))
    private void sable$onParticleTick(final Particle instance, final Operation<Void> original) {
        final ParticleExtension extension = ((ParticleExtension) instance);

        extension.sable$initialKickOut();
        original.call(instance);
        extension.sable$moveWithInheritedVelocity();
    }

    @Redirect(method = "crack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/DiggingParticle;setPower(F)Lnet/minecraft/client/particle/Particle;"))
    private Particle sable$addCrackParticle(final DiggingParticle particle, final float v, @Local(argsOnly = true) final BlockPos pos, @Local final BlockState state) {
        final Vector3d particlePosition = new Vector3d(particle.x, particle.y, particle.z);

        final SubLevel subLevel = Sable.HELPER.getContaining(this.level, particlePosition);
        if (subLevel != null) {
            final Vector3d velocity = new Vector3d(particle.xd, particle.yd, particle.zd);
            final Vector3d globalVelocity = subLevel.logicalPose().transformNormal(velocity);

            particle.xd = globalVelocity.x;
            particle.yd = globalVelocity.y;
            particle.zd = globalVelocity.z;

            particle.setPower(v);

            final Vector3d localVelocity = subLevel.logicalPose().transformNormalInverse(new Vector3d(particle.xd, particle.yd, particle.zd));

            particle.xd = localVelocity.x;
            particle.yd = localVelocity.y;
            particle.zd = localVelocity.z;
            ((ParticleExtension) particle).sable$setTrackingSubLevel((ClientSubLevel) subLevel, particlePosition);

            return particle;
        } else {
            return particle.setPower(v);
        }
    }

}
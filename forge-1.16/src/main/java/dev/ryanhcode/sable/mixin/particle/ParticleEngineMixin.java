package dev.ryanhcode.sable.mixin.particle;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinterface.particle.ParticleExtension;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.client.particle.DiggingParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Before ticking a particle, try and kick it from a {@link LevelPlot}
 */
@Mixin(ParticleManager.class)
public abstract class ParticleEngineMixin {

    @Shadow(aliases = {"func_78873_a"})
    public abstract void add(Particle particle);

    @Shadow(aliases = {"field_78878_a"})
    protected ClientWorld level;

    @Inject(method = "add", at = @At("TAIL"))
    private void sable$onParticleAdd(final Particle particle, final CallbackInfo ci) {
        ((ParticleExtension) particle).sable$initialKickOut();
    }

    @WrapOperation(method = "tickParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;tick()V"))
    private void sable$onParticleTick(final Particle instance, final Operation<Void> original) {
        final ParticleExtension extension = (ParticleExtension) instance;

        extension.sable$initialKickOut();
        original.call(instance);
        extension.sable$moveWithInheritedVelocity();
    }

    @Redirect(method = "crack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/DiggingParticle;setPower(F)Lnet/minecraft/client/particle/Particle;"))
    private Particle sable$addCrackParticle(final DiggingParticle particle, final float power) {
        return ((ParticleExtension) particle).sable$onCrack(power);
    }

}

package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.particles;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.fan.AirFlowParticle;
import com.simibubi.create.content.kinetics.fan.IAirCurrentSource;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AirFlowParticle.class)
public abstract class AirFlowParticleMixin extends SimpleAnimatedParticle {

    @Unique
    Vector3d sable$subLevelOrientation;
    @Shadow
    @Final
    private IAirCurrentSource source;

    protected AirFlowParticleMixin(final ClientWorld arg, final double d, final double e, final double f, final SpriteSet arg2, final float g) {
        super(arg, d, e, f, arg2, g);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    public void sable$fixAirflowParticle(final CallbackInfo ci) {
        if (this.source == null || this.source.getAirCurrent() == null || this.source.getAirCurrent().direction == null) {
            this.remove();
            ci.cancel();
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AxisAlignedBB;contains(DDD)Z", ordinal = 0))
    public boolean sable$reverseProjectPos(final AxisAlignedBB instance, final double x, final double y, final double z) {
        final SubLevel subLevel = Sable.HELPER.getContainingClient(this.source.getAirCurrentPos());
        if (subLevel != null) {
            return true;
        }

        return instance.contains(x, y, z);
    }

    @Redirect(method = "tick", at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vector3d;", ordinal = 0))
    public Vector3d sable$reverseProjectPos2(final double x, final double y, final double z) {
        final SubLevel subLevel = Sable.HELPER.getContainingClient(this.source.getAirCurrentPos());
        if (subLevel != null) {
            return subLevel.logicalPose().transformPositionInverse(new Vector3d(x, y, z));
        }

        return new Vector3d(x, y, z);
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/fan/IAirCurrentSource;getAirCurrent()Lcom/simibubi/create/content/kinetics/fan/AirCurrent;", ordinal = 1))
    public void sable$transformNormal(final CallbackInfo ci, @Local(ordinal = 1) final LocalRef<Vector3d> motion) {
        final SubLevel subLevel = Sable.HELPER.getContainingClient(this.source.getAirCurrentPos());

        if (subLevel != null) {
            if (this.sable$subLevelOrientation == null /*|| !this.source.getAirCurrent().pushing*/) {
                this.sable$subLevelOrientation = subLevel.logicalPose().transformNormal(motion.get());
            }
        } else {
            this.sable$subLevelOrientation = motion.get();
        }

        motion.set(this.sable$subLevelOrientation);
    }
}
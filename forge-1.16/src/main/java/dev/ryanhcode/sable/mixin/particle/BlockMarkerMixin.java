package dev.ryanhcode.sable.mixin.particle;

import dev.ryanhcode.sable.mixinterface.particle.ParticleSubLevelKickable;
import net.minecraft.client.particle.BarrierParticle;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.16.5 has no {@code BlockMarker} particle; {@link BarrierParticle} is the
 * closest equivalent non-colliding block marker particle.
 */
@Mixin(BarrierParticle.class)
public abstract class BlockMarkerMixin implements ParticleSubLevelKickable {

    @Override
    public boolean sable$shouldKickFromTracking() {
        return false;
    }

    @Override
    public boolean sable$shouldCollideWithTrackingSubLevel() {
        return false;
    }
}

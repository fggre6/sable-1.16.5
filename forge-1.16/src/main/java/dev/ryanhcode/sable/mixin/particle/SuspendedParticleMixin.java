package dev.ryanhcode.sable.mixin.particle;

import dev.ryanhcode.sable.api.particle.ParticleSubLevelKickable;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SuspendedTownParticle;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;

@Mixin(SuspendedTownParticle.class)
public abstract class SuspendedParticleMixin extends Particle implements ParticleSubLevelKickable {

    protected SuspendedParticleMixin(final ClientWorld clientLevel, final double d, final double e, final double f) {
        super(clientLevel, d, e, f);
    }

    @Override
    public void move(final double d, final double e, final double f) {
        super.move(d, e, f);

        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(this.level);
        if (container != null && container.isOccluded(new Vector3d(this.x, this.y, this.z))) {
            this.remove();
        }
    }

    @Override
    public boolean sable$shouldKickFromTracking() {
        return false;
    }

    @Override
    public boolean sable$shouldCollideWithTrackingSubLevel() {
        return false;
    }
}
package dev.ryanhcode.sable.mixinterface.particle;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.math.vector.Vector3d;

public interface ParticleExtension {

    void sable$initialKickOut();

    void sable$moveWithInheritedVelocity();

    void sable$setTrackingSubLevel(ClientSubLevel subLevel, Vector3d particlePosition);

    SubLevel sable$getTrackingSubLevel();

    /**
     * 1.16.5 port helper: Particle's position/velocity fields are protected, so the
     * crack-particle velocity conversion is performed inside ParticleMixin (which
     * shadows those fields) rather than in ParticleEngineMixin.
     */
    Particle sable$onCrack(float power);
}

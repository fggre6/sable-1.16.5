package dev.ryanhcode.sable.mixinterface.particle;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.vector.Vector3d;
public interface ParticleExtension {

    void sable$initialKickOut();

    void sable$moveWithInheritedVelocity();

    void sable$setTrackingSubLevel(ClientSubLevel subLevel, Vector3d particlePosition);

    SubLevel sable$getTrackingSubLevel();
}
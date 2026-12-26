package dev.ryanhcode.sable.mixin.particle;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.mixinterface.particle.ParticleSubLevelKickable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.particle.SuspendedTownParticle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16.5 port note: {@code sublevel/water_occlusion/**} (WaterOcclusionContainer)
 * is excluded from this build, so the original occlusion query is replaced with a
 * conservative check that removes suspended particles inside a sub-level's water.
 * Uses {@link Inject} at TAIL instead of overwriting move() so vanilla
 * SuspendedTownParticle.move logic is preserved.
 */
@Mixin(SuspendedTownParticle.class)
public abstract class SuspendedParticleMixin implements ParticleSubLevelKickable {

    @Shadow(aliases = {"field_187126_f"})
    protected double x;

    @Shadow(aliases = {"field_187127_g"})
    protected double y;

    @Shadow(aliases = {"field_187128_h"})
    protected double z;

    @Shadow(aliases = {"func_187112_i"})
    public abstract void remove();

    @Inject(method = "move", at = @At("TAIL"))
    private void sable$removeIfOccludedBySubLevelWater(final double d, final double e, final double f, final CallbackInfo ci) {
        final org.joml.Vector3d pos = new org.joml.Vector3d(this.x, this.y, this.z);
        final ClientSubLevelAccess access = Sable.HELPER.getContainingClient(pos);
        if (!(access instanceof ClientSubLevel)) {
            return;
        }

        final ClientSubLevel subLevel = (ClientSubLevel) access;
        final org.joml.Vector3d local = subLevel.logicalPose().transformPositionInverse(pos, new org.joml.Vector3d());
        final BlockPos localPos = new BlockPos(local.x, local.y, local.z);
        final ClientWorld subLevelWorld = subLevel.getLevel();
        if (subLevelWorld.hasChunkAt(localPos) && subLevelWorld.getFluidState(localPos).is(FluidTags.WATER)) {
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

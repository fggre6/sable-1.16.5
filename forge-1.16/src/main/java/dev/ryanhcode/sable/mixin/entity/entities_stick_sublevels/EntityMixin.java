package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.EntityStickExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import net.minecraft.network.play.server.SSpawnObjectPacket;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Allows entities to receive plot positions
 */
@Mixin(Entity.class)
public abstract class EntityMixin implements EntityStickExtension {

    @Shadow(aliases = {"func_70107_b"})
    public abstract void setPos(double x, double y, double z);

    @Shadow(aliases = {"func_174828_a"})
    public abstract void moveTo(double d, double e, double f);

    @Unique
    private org.joml.Vector3d sable$plotPosition = null;

    @Inject(method = "tick", at = @At("RETURN"))
    private void sable$updateSubLevelPosition(final CallbackInfo ci) {
        final Entity self = (Entity) (Object) this;

        // non wompy wompy
        if (this.sable$plotPosition != null) {
            final SubLevelAccess subLevel = Sable.HELPER.getContaining(((Entity)(Object)this).level, this.sable$plotPosition);

            if (subLevel != null) {
                final org.joml.Vector3d globalPos = subLevel.logicalPose().transformPosition(this.sable$plotPosition);
                this.setPos(globalPos.x, globalPos.y, globalPos.z);
                ((EntityMovementExtension) this).sable$setTrackingSubLevel((SubLevel) subLevel);
            } else {
                this.sable$plotPosition = null;
            }
        } else if (((Entity)(Object)this).level.isClientSide && !(self instanceof PlayerEntity && ((PlayerEntity) self).isLocalPlayer()) && !(self instanceof ItemEntity)) {
            // if we're on the client and the plot position doesn't exist, this must mean the entity was recently
            // networked out of the plot, so let's get rid of the tracking sub-level
            ((EntityMovementExtension) this).sable$setTrackingSubLevel(null);
        }
    }

    @Override
    public void sable$plotLerpTo(final org.joml.Vector3d pos, final int lerpSteps) {
        this.sable$setPlotPosition(pos);
    }

    @Override
    public void sable$setPlotPosition(@Nullable final org.joml.Vector3d position) {
        this.sable$plotPosition = position;
    }

    @Override
    public @Nullable org.joml.Vector3d sable$getPlotPosition() {
        return this.sable$plotPosition;
    }

    // TODO: recreateFromPacket does not exist in 1.16.5 - entity creation from packets is handled differently
    // @Inject(method = "recreateFromPacket", at = @At("TAIL"))
    // public void sable$recreateFromPacket(final SSpawnObjectPacket packet, final CallbackInfo ci) {
    //     if (!EntitySubLevelUtil.shouldKick((Entity) (Object) this)) return;
    //
    //     final double packetX = packet.getX();
    //     final double packetY = packet.getY();
    //     final double packetZ = packet.getZ();
    //
    //     final SubLevelAccess packetSubLevel = Sable.HELPER.getContaining(((Entity)(Object)this).level, new org.joml.Vector3d(packetX, packetY, packetZ));
    //     if (packetSubLevel != null) {
    //         final org.joml.Vector3d globalPacketPos = packetSubLevel.logicalPose().transformPosition(new org.joml.Vector3d(packetX, packetY, packetZ));
    //         this.moveTo(globalPacketPos.x, globalPacketPos.y, globalPacketPos.z);
    //     }
    // }
}
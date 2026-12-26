package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.LivingEntityStickExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.network.play.server.SSpawnObjectPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements LivingEntityStickExtension {


    @Shadow(aliases = {"field_70716_bi"})
    protected int lerpSteps;
    @Shadow(aliases = {"field_184626_bk"})
    protected double lerpYRot;
    @Shadow(aliases = {"field_70709_bj"})
    protected double lerpXRot;

    @Shadow protected abstract void updateWalkAnimation(float f);

    @Unique
    private org.joml.Vector3d sable$lerpTarget = new org.joml.Vector3d();

    @Unique
    private int sable$sableLerpSteps;

    @Unique
    private int sable$sableRotLerpSteps;

    public LivingEntityMixin(final EntityType<?> entityType,
                             final World level) {
        super(entityType, level);
    }

    @Override
    public void sable$setupLerp() {
        // Prevent vanilla lerp from happening
        if (this.sable$getPlotPosition() != null && this.lerpSteps > 0) {
            this.sable$sableRotLerpSteps = this.lerpSteps;
            this.lerpSteps = 0;
        }
    }

    @Override
    public void sable$applyLerp() {
        final org.joml.Vector3d plotPos = this.sable$getPlotPosition();
        if (plotPos == null) {
            this.sable$sableLerpSteps = 0;
            this.sable$sableRotLerpSteps = 0;
            return;
        }

        if (this.sable$sableLerpSteps > 0) {
            this.sable$setPlotPosition(plotPos.lerp(this.sable$lerpTarget, 1.0 / this.sable$sableLerpSteps));
            --this.sable$sableLerpSteps;
        }
        if (this.sable$sableRotLerpSteps > 0) {
            final double difference = MathHelper.wrapDegrees(this.lerpYRot - (double) this.yRot);
            this.yRot = this.yRot + (float) difference / (float) this.sable$sableRotLerpSteps;
            this.xRot = this.xRot + (float) (this.lerpXRot - (double) this.xRot) / (float) this.sable$sableRotLerpSteps;
            --this.sable$sableRotLerpSteps;
            // 1.16.5: setRot not needed, fields already set above
        }
    }


    @Override
    public org.joml.Vector3d sable$getLerpTarget() {
        return this.sable$lerpTarget;
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void sable$updateRotLerp(final CallbackInfo ci) {
        this.sable$setupLerp();
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;setDeltaMovement(DDD)V", shift = At.Shift.BEFORE))
    private void sable$updatePlotPosition(final CallbackInfo ci) {
        this.sable$applyLerp();
    }


    @Override
    public void sable$plotLerpTo(final org.joml.Vector3d pos, final int lerpSteps) {
        this.sable$lerpTarget = pos;
        this.sable$sableLerpSteps = lerpSteps;
    }

    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 0)
    private double sable$modifyXDifference(final double x) {
        return this.sable$getDifference(true).x;
    }


    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 1)
    private double sable$modifyZDifference(final double x) {
        return this.sable$getDifference(true).z;
    }

    // TODO: calculateEntityAnimation does not exist in 1.16.5 - needs alternative approach
    // @Redirect(method = "calculateEntityAnimation", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;updateWalkAnimation(F)V"))
    // private void sable$walkAnimation(final LivingEntity instance, final float g, final boolean pIncludeHeight) {
    //     final org.joml.Vector3d delta = this.sable$getDifference(false);
    //     final float f = (float) MathHelper.length(delta.x, pIncludeHeight ? delta.y : 0.0D, delta.z);
    //
    //     this.updateWalkAnimation(f);
    //
    // }

    @Unique
    private org.joml.Vector3d sable$getDifference(final boolean countLocalPlayer) {
        org.joml.Vector3d currentPos = JOMLConversion.toJOML(this.position());
        org.joml.Vector3d oldPos = new org.joml.Vector3d(this.xo, this.yo, this.zo);

        org.joml.Vector3d delta = currentPos.sub(oldPos);

        final SubLevel trackingSubLevel = (SubLevel) Sable.HELPER.getTrackingSubLevel(this);

        if (trackingSubLevel != null && (countLocalPlayer || !(((Object)this) instanceof PlayerEntity && ((PlayerEntity) (Object) this).isLocalPlayer()))) {
            final Pose3d pose = trackingSubLevel.logicalPose();
            final Pose3dc lastPose = trackingSubLevel.lastPose();
            currentPos = pose.transformPositionInverse(currentPos);
            oldPos = lastPose.transformPositionInverse(oldPos);
            delta = currentPos.sub(oldPos);
            delta = pose.transformNormal(delta);
        }

        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation(this, 1.0f);
        if (orientation != null) {
            delta = orientation.transformInverse(delta);
        }


        return delta;
    }

    // TODO: recreateFromPacket does not exist in 1.16.5 - entity creation from packets is handled differently
    // @Inject(method = "recreateFromPacket", at = @At("TAIL"))
    // public void sable$recreateFromPacket(final SSpawnObjectPacket packet, final CallbackInfo ci) {
    //     if(!EntitySubLevelUtil.shouldKick(this)) return;
    //
    //     final double packetX = packet.getX();
    //     final double packetY = packet.getY();
    //     final double packetZ = packet.getZ();
    //
    //     final SubLevel packetSubLevel = (SubLevel) Sable.HELPER.getContaining(this.level, packetX, packetZ);
    //     if (packetSubLevel != null) {
    //         final org.joml.Vector3d globalPacketPos = packetSubLevel.logicalPose().transformPosition(new org.joml.Vector3d(packetX, packetY, packetZ));
    //         this.setPos(globalPacketPos.x, globalPacketPos.y, globalPacketPos.z);
    //     }
    // }
}
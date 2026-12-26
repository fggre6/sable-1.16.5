package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinhelpers.entity.entity_riding_sub_level_vehicle.EntityRidingSubLevelVehicleHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import net.minecraft.command.arguments.EntityAnchorArgument;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow
    @Nullable
    private Entity vehicle;

    @Shadow
    private Vector3d position;

    @Shadow
    public abstract void setPos(Vector3d vec3);

    @Shadow
    public abstract boolean hasPassenger(Entity entity);

    @Shadow
    public abstract Vector3d position();

    @Shadow
    protected abstract ListNBT newDoubleList(double... ds);

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract double getY();

    @Shadow
    public abstract double getZ();

    @Shadow
    public World level;

    @Shadow @Nullable public abstract Entity getVehicle();

    @Shadow public abstract void lookAt(EntityAnchorArgument.Type arg, Vector3d arg2);

    @Shadow public abstract float getYRot();

    @Shadow public abstract void setDeltaMovement(Vector3d vec3);

    @Shadow public abstract Vector3d getDeltaMovement();

    // 1.16.5: Entity#move uses getHorizontalDistanceSqr(vec3) to update walkDist.
    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getHorizontalDistanceSqr(Lnet/minecraft/util/math/vector/Vector3d;)D"))
    private double sable$fixWalkDistance(final Vector3d vec, final Operation<Double> original) {
        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation((Entity) (Object) this, 1.0f);
        if (orientation == null) return original.call(vec);

        return original.call(JOMLConversion.toMojang(orientation.transformInverse(JOMLConversion.toJOML(vec))));
    }

    @Inject(method = "moveRelative", at = @At("HEAD"), cancellable = true)
    public void moveRelative(final float f, final Vector3d vec3, final CallbackInfo ci) {
        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation((Entity) (Object) this, 1.0f);
        if (orientation == null) return;

        final Vector3d inputVector = getInputVector(vec3, f, this.getYRot());
        final Vector3d impulse = JOMLConversion.toMojang(orientation.transform(JOMLConversion.toJOML(inputVector)));
        this.setDeltaMovement(this.getDeltaMovement().add(impulse));
        ci.cancel();
    }

    @Shadow
    private static Vector3d getInputVector(final Vector3d vec3, final float f, final float g) {
        return Vector3d.ZERO;
    }

    @Inject(method = "rideTick", at = @At("TAIL"))
    public void sable$onRidingTick(final CallbackInfo ci) {
        if (this.vehicle == null) return;

        final SubLevelAccess vehicleSubLevel = Sable.HELPER.getContaining(this.vehicle);
        if (vehicleSubLevel == null) return;
        if (Sable.HELPER.getContaining(this.level, this.position) != vehicleSubLevel) return;

        final Vector3d pos = EntityRidingSubLevelVehicleHelper.kickRidingEntity((Entity) (Object) this, (SubLevel) vehicleSubLevel);
        this.setPos(pos);
    }

    @Inject(method = "positionRider(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    public void sable$onPositionRider(final Entity entity, final CallbackInfo ci) {
        if (!this.hasPassenger(entity)) return;

        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(this.level, entity.position());
        if (!(subLevelAccess instanceof SubLevel)) return;

        final Vector3d pos = EntityRidingSubLevelVehicleHelper.kickRidingEntity(entity, (SubLevel) subLevelAccess);
        entity.setPos(pos);
    }

    @Redirect(method = "saveWithoutId", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundNBT;put(Ljava/lang/String;Lnet/minecraft/nbt/INBT;)Lnet/minecraft/nbt/INBT;", ordinal = 0))
    public INBT sable$fixPassengerSaving(final CompoundNBT instance, final String string, final INBT tag) {
        if (!EntitySubLevelUtil.shouldKick((Entity) (Object) this)) {
            return instance.put(string, tag);
        }

        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(this.vehicle);
        if (subLevelAccess instanceof ServerSubLevel) {
            final INBT newPositionTag = this.newDoubleList(
                    this.getX(),
                    this.getY(),
                    this.getZ()
            );
            final INBT result = instance.put(string, newPositionTag);

            if ((Object) this instanceof ServerPlayerEntity) {
                final ServerPlayerEntity serverPlayer = (ServerPlayerEntity) (Object) this;
                final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad((ServerWorld) this.level);
                final UUID loginPointUUID = data.generateTrackingPoint(serverPlayer, (ServerSubLevel) subLevelAccess);
                if (loginPointUUID != null) {
                    instance.putUUID("LoginPoint", loginPointUUID);
                }
            }

            return result;
        }

        return instance.put(string, tag);
    }
}

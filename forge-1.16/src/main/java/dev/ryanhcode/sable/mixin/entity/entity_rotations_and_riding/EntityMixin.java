package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinhelpers.entity.entity_riding_sub_level_vehicle.EntityRidingSubLevelVehicleHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import net.minecraft.command.arguments.EntityAnchorArgument;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.jetbrains.annotations.Nullable;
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

    @Shadow(aliases = {"field_233557_ao_"})
    private Vector3d position;

    @Shadow
    public abstract void setPos(Vector3d vec3);

    @Shadow
    public abstract boolean hasPassenger(Entity entity);

    @Shadow(aliases = {"func_213303_ch"})
    public abstract Vector3d position();

    @Shadow
    protected abstract ListNBT newDoubleList(double... ds);

    @Shadow(aliases = {"func_226277_ct_"})
    public abstract double getX();

    @Shadow(aliases = {"func_226280_cy_"})
    public abstract double getY();

    @Shadow(aliases = {"func_226281_cx_"})
    public abstract double getZ();

    @Shadow public abstract World level();

    @Shadow @Nullable public abstract Entity getVehicle();

    @Shadow public abstract Vector3d getLookAngle();

    @Shadow public abstract void lookAt(EntityAnchorArgument.Type arg, Vector3d arg2);

    @Shadow public abstract float getXRot();

    @Shadow public abstract float getYRot();

    @Shadow
    protected static Vector3d getInputVector(final Vector3d vec3, final float f, final float g) {
        return null;
    }

    @Shadow public abstract void setDeltaMovement(Vector3d vec3);

    @Shadow public abstract Vector3d getDeltaMovement();

    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;horizontalDistance()D"))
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

    @Inject(method = "rideTick", at = @At("TAIL"))
    public void sable$onRidingTick(final CallbackInfo ci) {
        if (this.vehicle == null) return;

        final ActiveSableCompanion helper = Sable.HELPER;
        final SubLevel vehicleSubLevel = helper.getContaining(this.vehicle);
        if (vehicleSubLevel == null) return;
        if (helper.getContaining(((Entity)(Object)this).level, this.position) != vehicleSubLevel) return;

        final Vector3d pos = EntityRidingSubLevelVehicleHelper.kickRidingEntity((Entity) (Object) this, vehicleSubLevel);
        this.setPos(pos);
    }

    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
    public void sable$onPositionRider(final Entity entity, final CallbackInfo ci) {
        if (!this.hasPassenger(entity)) return;

        final SubLevel subLevel = Sable.HELPER.getContaining(((Entity)(Object)this).level, entity.position());
        if (subLevel == null) return;

        final Vector3d pos = EntityRidingSubLevelVehicleHelper.kickRidingEntity(entity, subLevel);
        entity.setPos(pos);
    }

    @Redirect(method = "saveWithoutId", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundNBT;put(Ljava/lang/String;Lnet/minecraft/nbt/INBT;)Lnet/minecraft/nbt/INBT;", ordinal = 0))
    public INBT sable$fixPassengerSaving(final CompoundNBT instance, final String string, final INBT tag) {
        if (!EntitySubLevelUtil.shouldKick((Entity) (Object) this)) {
            return instance.put(string, tag);
        }

        final SubLevel subLevel = Sable.HELPER.getContaining(this.vehicle);
        if (subLevel != null) {
            final INBT newPositionTag = this.newDoubleList(
                    this.getX(),
                    this.getY(),
                    this.getZ()
            );

            if ((Object)this instanceof ServerPlayer) {
                final ServerPlayer serverPlayer = (ServerPlayer) (Object)this;
                final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad((ServerWorld) this.level());
                final UUID loginPointUUID = data.generateTrackingPoint(serverPlayer, (ServerSubLevel) subLevel);
                if (loginPointUUID != null) {
                    instance.putUUID("LoginPoint", loginPointUUID);
                }
            }

            return instance.put(string, newPositionTag);
        }

        return instance.put(string, tag);
    }
}
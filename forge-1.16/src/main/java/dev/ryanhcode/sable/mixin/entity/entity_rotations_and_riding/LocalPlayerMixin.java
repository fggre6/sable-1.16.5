package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.command.arguments.EntityAnchorArgument;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class LocalPlayerMixin extends PlayerEntity {

    public LocalPlayerMixin(final World level, final BlockPos blockPos, final float f, final GameProfile gameProfile) {
        super(level, blockPos, f, gameProfile);
    }

    // 1.16.5: ClientPlayerEntity#aiStep has no JOML Vector3d.add(DDD) call (Mojang vector math instead).
    // require = 0 safely disables this redirect on 1.16.5.
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/org/joml/Vector3d;add(DDD)Lnet/minecraft/world/phys/org/joml/Vector3d;", ordinal = 0), require = 0)
    private org.joml.Vector3d sable$modifyFlightDir(final org.joml.Vector3d instance, final double x, final double y, final double z) {
        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation(this, 1.0f);
        if (orientation == null) {
            return instance.add(x, y, z);
        }

        final org.joml.Vector3d dir = orientation.transform(new org.joml.Vector3d(x, y, z));
        return instance.add(dir.x, dir.y, dir.z);
    }

    @Unique
    public final org.joml.Vector3d sable$calculateViewVector2(final float f, final float g) {
        final float h = f * (float) (Math.PI / 180.0);
        final float i = -g * (float) (Math.PI / 180.0);
        final float j = MathHelper.cos(i);
        final float k = MathHelper.sin(i);
        final float l = MathHelper.cos(h);
        final float m = MathHelper.sin(h);
        return new org.joml.Vector3d(k * l, -m, j * l);
    }

    @Inject(method = "startRiding(Lnet/minecraft/entity/Entity;Z)Z", at = @At("RETURN"))
    private void sable$onStartRiding(final Entity entity, final boolean bl, final CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || !EntitySubLevelUtil.shouldKick(this)) {
            return;
        }

        final Entity vehicle = this.getVehicle();
        if (vehicle == null) {
            return;
        }

        final SubLevel subLevel = Sable.HELPER.getContaining(vehicle);
        if (subLevel != null) {
            final org.joml.Vector3d lookDir = this.sable$calculateViewVector2(this.getXRot(), this.getYRot());
            final org.joml.Vector3d localLookDir = subLevel.logicalPose().transformNormalInverse(lookDir);

            vehicle.positionRider(this);
            this.xOld = this.getX();
            this.yOld = this.getY();
            this.zOld = this.getZ();
            this.lookAt(EntityAnchorArgument.Type.FEET, this.position().add(JOMLConversion.toMojang(localLookDir)));
        }
    }

    @Inject(method = "removeVehicle", at = @At("HEAD"))
    private void sable$onStopRiding(final CallbackInfo ci) {
        if (!EntitySubLevelUtil.shouldKick(this)) {
            return;
        }

        final Entity vehicle = this.getVehicle();
        if (vehicle == null) {
            return;
        }

        final SubLevel subLevel = Sable.HELPER.getContaining(vehicle);
        if (subLevel != null) {
            final org.joml.Vector3d lookDir = this.sable$calculateViewVector2(this.getXRot(), this.getYRot());
            final org.joml.Vector3d globalLookDir = subLevel.logicalPose().transformNormal(lookDir);

            this.lookAt(EntityAnchorArgument.Type.FEET, this.position().add(JOMLConversion.toMojang(globalLookDir)));
        }
    }

    @Unique
    private void sable$dismountVehicle(final Entity entity) {
        final SableCompanion helper = Sable.HELPER;
        final World level = this.level;
        final org.joml.Vector3d dismountPos;

        if (this.isRemoved()) {
            dismountPos = JOMLConversion.toJOML(this.position());
        } else if (!entity.isRemoved() && !level.getBlockState(entity.blockPosition()).is(BlockTags.PORTALS)) {
            dismountPos = JOMLConversion.toJOML(entity.getDismountLocationForPassenger(this));
        } else {
            final double d = Math.max(this.getY(), helper.projectOutOfSubLevel(level, entity.position()).y());
            dismountPos = new org.joml.Vector3d(this.getX(), d, this.getZ());
        }

        helper.projectOutOfSubLevel(level, dismountPos);
        this.setPos(dismountPos.x, dismountPos.y, dismountPos.z);
    }

    // 1.16.5: ClientPlayerEntity overrides removeVehicle() (not stopRiding()) for client-side dismount.
    @Override
    public void removeVehicle() {
        final Entity vehicle = this.getVehicle();
        super.removeVehicle();

        if (this.level.isClientSide && vehicle != null && vehicle != this.getVehicle() && Sable.HELPER.getContaining(vehicle) != null) {
            this.sable$dismountVehicle(vehicle);
        }
    }
}

package dev.ryanhcode.sable.mixin.entity.entity_sublevel_collision;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.index.SableTags;
import dev.ryanhcode.sable.mixinterface.EntityExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LevelExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LivingEntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;
import java.util.UUID;

@Mixin(value = Entity.class, priority = 1100)
public abstract class EntityMixin implements EntityMovementExtension {

    @Unique
    private boolean sable$minorHorizontalCollision;
    @Unique
    private SubLevel sable$trackingSubLevel = null;
    @Unique
    private UUID sable$lastTrackingSubLevelId = null;
    @Unique
    @Nullable
    private BlockState sable$inBlockState;
    @Unique
    private SubLevelEntityCollision.CollisionInfo sable$collisionInfo = null;

    @Shadow(aliases = {"field_233557_ao_"})
    private Vector3d position;

    @Shadow(aliases = {"field_233558_ap_"})
    private BlockPos blockPosition;

    @Shadow(remap = false)
    public boolean field_70123_F; // horizontalCollision

    @Shadow(remap = false)
    public boolean field_70124_G; // verticalCollision

    @Shadow(remap = false)
    public boolean field_70122_E; // onGround

    @Shadow(remap = false)
    public World field_70170_p; // level

    @Shadow(aliases = {"func_213306_e"})
    protected abstract Vector3d collide(Vector3d vec3);

    @Unique
    private BlockPos sable$inBlockStatePos = BlockPos.ZERO;

    // 1.16.5 Entity#move assigns onGround directly via PUTFIELD instead of calling
    // setOnGround(Z)V (which only exists in newer versions). Inject right after that write.
    @Inject(method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;onGround:Z", ordinal = 0, shift = At.Shift.AFTER))
    public void sable$moveInjectSetOnGround(final MoverType moverType, final Vector3d vec3, final CallbackInfo ci) {
        if (this.sable$collisionInfo == null) {
            return;
        }

        this.field_70123_F = this.sable$collisionInfo.horizontalCollision;
        this.field_70124_G = this.sable$collisionInfo.verticalCollision;
        this.field_70122_E = this.sable$collisionInfo.verticalCollisionBelow;
        this.sable$minorHorizontalCollision = this.sable$collisionInfo.minorHorizontalCollision;
    }

    @WrapOperation(method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/entity/Entity;)V"))
    public void updateEntityAfterFallOn(final Block instance, final IBlockReader arg, final Entity arg2, final Operation<Void> original) {
        if (this.field_70124_G) {
            original.call(instance, arg, arg2);
        }
    }

    @Redirect(method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;"))
    public Vector3d sable$collideRedirect(final Entity entity, final Vector3d collisionMotion) {
        final Entity self = (Entity) (Object) this;
        final Vector3d motion = collisionMotion;

        Vector3d velocity = Vector3d.ZERO;

        if (self instanceof LivingEntity) {
            final LivingEntity livingEntity = (LivingEntity) self;
            velocity = JOMLConversion.toMojang(((LivingEntityMovementExtension) livingEntity).sable$getInheritedVelocity());
        }

        final SubLevel preTrackingSubLevel = this.sable$trackingSubLevel;
        final Vector3d preDeltaMovement = this.getDeltaMovement();

        this.sable$collisionInfo = SubLevelEntityCollision.collide(entity, motion, velocity, ((LevelExtension) this.field_70170_p).sable$getJOMLSink());
        this.sable$collisionInfo.preTrackingSubLevel = preTrackingSubLevel;
        this.sable$collisionInfo.preDeltaMovement = preDeltaMovement;

        if (this.sable$collisionInfo.trackingSubLevel != null) {
            if (this.sable$collisionInfo.verticalCollisionBelow) {
                this.sable$trackingSubLevel = this.sable$collisionInfo.trackingSubLevel;
            }
        } else if (!(entity instanceof ServerPlayerEntity)) {
            this.sable$trackingSubLevel = null;
        }

        final Vector3d beforeVanillaCollision = this.sable$collisionInfo.motion;
        final Vector3d afterVanillaCollision = this.collide(beforeVanillaCollision);

        final boolean xCollision = !MathHelper.equal(beforeVanillaCollision.x, afterVanillaCollision.x);
        final boolean zCollision = !MathHelper.equal(beforeVanillaCollision.z, afterVanillaCollision.z);
        this.sable$collisionInfo.horizontalCollision |= xCollision || zCollision;

        if (beforeVanillaCollision.y != afterVanillaCollision.y) {
            this.sable$trackingSubLevel = null;
        }

        this.sable$collisionInfo.verticalCollision |= beforeVanillaCollision.y != afterVanillaCollision.y;
        this.sable$collisionInfo.verticalCollisionBelow |= this.sable$collisionInfo.verticalCollision && collisionMotion.y < 0.0;
        if (this.field_70123_F) {
            this.sable$minorHorizontalCollision = false;
        }

        if (this.sable$trackingSubLevel != null) {
            if (this.sable$trackingSubLevel.isRemoved())
                this.sable$trackingSubLevel = null;
        }

        return afterVanillaCollision;
    }

    @Inject(method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V", at = @At(value = "TAIL"))
    public void sable$moveInjectTail(final MoverType moverType, final Vector3d vec3, final CallbackInfo ci) {
        if (this.sable$collisionInfo != null) {
            this.field_70123_F |= this.sable$collisionInfo.subLevelHorizontalCollision;
        }

        if (!(((Object) this) instanceof LivingEntity)) {
            if (this.sable$collisionInfo != null && this.sable$collisionInfo.inheritedMotion != null) {
                if (this.sable$collisionInfo.inheritedMotion.lengthSqr() > Math.pow(0.000001, 2)) {
                    this.setPos(this.position.add(((EntityExtension) this).sable$vanillaCollide(this.sable$collisionInfo.inheritedMotion)));
                }
            }
        }
    }

    @Shadow(aliases = {"func_70107_b"})
    public abstract void setPos(double x, double y, double z);

    public void setPos(Vector3d vec3) {
        this.setPos(vec3.x, vec3.y, vec3.z);
    }

    @Shadow(aliases = {"func_184187_bx"})
    @Nullable
    public abstract Entity getVehicle();

    @Shadow(aliases = {"func_213322_ci"})
    public abstract Vector3d getDeltaMovement();

    @Shadow(aliases = {"func_174813_aQ"})
    public abstract AxisAlignedBB getBoundingBox();

    @Shadow(aliases = {"func_70106_y"})
    public abstract void remove();

    @Shadow(aliases = {"func_200600_R"})
    public abstract EntityType<?> getType();

    @Shadow(aliases = {"func_174812_G"})
    public abstract void kill();

    @Inject(method = "tick", at = @At("TAIL"))
    public void sable$tickInject(final CallbackInfo ci) {
        final SableCompanion helper = Sable.HELPER;
        final Entity vehicle = this.getVehicle();
        final SubLevel containingSubLevel = (SubLevel) helper.getContaining((Entity) (Object) this);

        if (containingSubLevel != null) {
            this.sable$trackingSubLevel = null;
        } else if (vehicle != null) {
            final SubLevel vehicleSubLevel = (SubLevel) (Object) helper.getContaining(vehicle);

            if (vehicleSubLevel != null) {
                this.sable$trackingSubLevel = vehicleSubLevel;
            } else {
                this.sable$trackingSubLevel = (SubLevel) (Object) Sable.HELPER.getTrackingSubLevel(vehicle);
            }
        }

        if (this.sable$trackingSubLevel != null) {
            if (this.sable$trackingSubLevel.isRemoved())
                this.sable$trackingSubLevel = null;
        }

        if (containingSubLevel != null) {
            try {
                if (!this.getBoundingBox().intersects(containingSubLevel.getPlot().getBoundingBox().toAABB().inflate(1.0)) && this.getType().is(SableTags.DESTROY_WHEN_LEAVING_PLOT)) {
                    this.kill();
                }
            } catch (IllegalStateException e) {
            }
        }
    }

    @Override
    public BlockPos sable$getInBlockStatePos() {
        return this.sable$inBlockStatePos;
    }

    @Inject(method = "checkInsideBlocks", at = @At("HEAD"), cancellable = true)
    private void sable$checkInsideBlocksInject(final CallbackInfo ci) {
        final World level = this.field_70170_p;

        this.sable$inBlockState = level.getBlockState(this.blockPosition);
        this.sable$inBlockStatePos = this.blockPosition;

        final Iterable<SubLevel> intersecting = (Iterable<SubLevel>) (Iterable<?>) Sable.HELPER.getAllIntersecting(this.field_70170_p,
            new BoundingBox3d(
                this.blockPosition.getX(), this.blockPosition.getY(), this.blockPosition.getZ(),
                this.blockPosition.getX() + 1, this.blockPosition.getY() + 1, this.blockPosition.getZ() + 1
            ));

        final Iterator<SubLevel> iter = intersecting.iterator();
        while (this.sable$inBlockState.isAir() && iter.hasNext()) {
            final SubLevel subLevel = iter.next();
            final BlockPos localBlockPos = new BlockPos(
                JOMLConversion.toMojang(subLevel.logicalPose().transformPositionInverse(
                    JOMLConversion.toJOML(this.position.add(0.0, 0.001, 0.0))
                ))
            );
            this.sable$inBlockState = level.getBlockState(localBlockPos);
            this.sable$inBlockStatePos = localBlockPos;
        }
    }

    @Override
    public SubLevel sable$getTrackingSubLevel() {
        return this.sable$trackingSubLevel;
    }

    @Override
    public UUID sable$getLastTrackingSubLevelID() {
        return this.sable$lastTrackingSubLevelId;
    }

    @Override
    public void sable$setTrackingSubLevel(final SubLevel subLevel) {
        this.sable$trackingSubLevel = subLevel;
        if (subLevel != null) {
            this.sable$setLastTrackingSubLevelID(subLevel.getUniqueId());
        }
    }

    @Override
    public void sable$setLastTrackingSubLevelID(final UUID uuid) {
        this.sable$lastTrackingSubLevelId = uuid;
    }

    @Override
    public SubLevelEntityCollision.CollisionInfo sable$getCollisionInfo() {
        return this.sable$collisionInfo;
    }

    @Override
    public void sable$setPosField(final Vector3d newPosition) {
        this.position = newPosition;
    }
}
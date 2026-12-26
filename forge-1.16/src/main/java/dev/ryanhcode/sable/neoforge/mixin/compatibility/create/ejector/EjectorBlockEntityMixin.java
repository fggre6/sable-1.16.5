package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.ejector;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.logistics.depot.EntityLauncher;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.ejector.SubLevelScanResult;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;import net.minecraft.util.math.shapes.ISelectionContext;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes weighted ejectors apply an impulse to sub-levels above them
 */
@Mixin(EjectorBlockEntity.class)
public abstract class EjectorBlockEntityMixin extends SmartBlockEntity {

    @Unique
    private static final int SUB_LEVEL_SCAN_TIME = 2;
    @Shadow
    EjectorBlockEntity.State state;
    @Shadow
    boolean powered;
    @Shadow
    EntityLauncher launcher;
    @Unique
    private int sable$scanTimer = SUB_LEVEL_SCAN_TIME;
    @Unique
    private int sable$readyTimer = 0;

    public EjectorBlockEntityMixin(final TileEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    public abstract void activate();

    @Shadow
    protected abstract Direction getFacing();

    @Inject(method = "activateDeferred", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/depot/EjectorBlockEntity;launchItems()V"))
    public void sable$launchSubLevels(final CallbackInfo ci) {
        final SubLevelScanResult scanResult = this.sable$lookForLaunchableSubLevels();
        if (scanResult == null) return;

        final ServerSubLevel otherSubLevel = scanResult.serverSubLevel();
        final SubLevelPhysicsSystem physicsSystem = SubLevelContainer.getContainer((ServerWorld) this.level).physicsSystem();

        final BlockPos blockPos = this.getBlockPos();
        final SubLevel containingSubLevel = Sable.HELPER.getContaining(this.level, blockPos);

        // math to compute the impulse to launch a 1 kpg sub-level to the target
        // authored by Eriksonn
        final double c = 3.0 * Math.max(1.0, this.launcher.getHorizontalDistance() / 10.0); // velocity constraint [m/s]
        final double px = this.launcher.getHorizontalDistance();
        final double py = this.launcher.getVerticalDistance();

        final double g = -DimensionPhysicsData.getGravity(this.level, JOMLConversion.atCenterOf(blockPos)).y;

        double vx = c;
        if (py > 0) {
            vx = Math.min(c, px * Math.sqrt(0.5 * g / py));
        }

        final double vy = vx * py / px + 0.5 * g * px / vx;

        final org.joml.Vector3d verticalImpulse = new org.joml.Vector3d(0.0, vy, 0.0);

        final org.joml.Vector3d localHit = org.joml.Vector3d.atLowerCornerOf(this.getFacing().getNormal()).scale(vx)
                .add(verticalImpulse);

        final org.joml.Vector3d globalHitDirection = containingSubLevel != null ?
                containingSubLevel.logicalPose().transformNormal(localHit) :
                localHit;

        final RigidBodyHandle otherHandle = physicsSystem.getPhysicsHandle(otherSubLevel);
        otherHandle.applyImpulseAtPoint(scanResult.result().getBlockPos().getCenter(), otherSubLevel.logicalPose().transformNormalInverse(globalHitDirection));

        if (containingSubLevel != null) {
            final RigidBodyHandle handle = physicsSystem.getPhysicsHandle((ServerSubLevel) containingSubLevel);
            handle.applyImpulseAtPoint(blockPos.getCenter(), containingSubLevel.logicalPose().transformNormalInverse(globalHitDirection).scale(-1.0));
        }
    }

    @WrapOperation(method = "activateDeferred", at= @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setPos(DDD)V"))
    public void setPos(final Entity instance, final double x, final double y, final double z, final Operation<Void> original) {
        final org.joml.Vector3d projected = Sable.HELPER.projectOutOfSubLevel(instance.level(), new org.joml.Vector3d(x, y, z));
        original.call(instance, projected.x, projected.y, projected.z);
    }

    @Unique
    private @Nullable SubLevelScanResult sable$lookForLaunchableSubLevels() {
        final ActiveSableCompanion helper = Sable.HELPER;
        final SubLevel containingSubLevel = helper.getContaining(this);
        final BlockPos blockPos = this.getBlockPos();
        final RayTraceContext clipContext = new RayTraceContext(blockPos.getCenter(), org.joml.Vector3d.upFromBottomCenterOf(blockPos, 1.0), RayTraceContext.Block.COLLIDER, RayTraceContext.Fluid.NONE, CollisionContext.empty());
        final ClipContextExtension extension = (ClipContextExtension) clipContext;

        // Ignore the main world. We only care about sub-levels.
        extension.sable$setIgnoreMainLevel(true);
        extension.sable$setIgnoredSubLevel(containingSubLevel);

        final BlockRayTraceResult result = this.level.clip(clipContext);

        if (result.getType() == RayTraceResult.Type.MISS) return null;

        final SubLevel subLevel = helper.getContaining(this.level, result.getLocation());
        if (!(subLevel instanceof ServerSubLevel)) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            return null;
        }

        return new SubLevelScanResult(result, serverSubLevel);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    public void sable$tick(final CallbackInfo ci) {
        if (this.level.isClientSide && !this.isVirtual()) return;

        this.sable$scanTimer--;

        if (this.sable$scanTimer <= 0) {
            this.sable$scanTimer = SUB_LEVEL_SCAN_TIME;

            if (this.state == EjectorBlockEntity.State.RETRACTING ||
                    this.powered ||
                    this.launcher.getHorizontalDistance() == 0) {
                this.sable$readyTimer = 0;
                return;
            }

            final SubLevelScanResult result = this.sable$lookForLaunchableSubLevels();

            if (result != null) {
                this.sable$readyTimer++;
            } else {
                this.sable$readyTimer = 0;
            }

            if (this.sable$readyTimer > 3) {
                this.activate();
                this.notifyUpdate();
                this.sable$readyTimer = 0;
            }
        }
    }
}
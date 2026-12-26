package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.MobEntity;
import net.minecraft.pathfinding.FlyingNodeProcessor;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.NodeProcessor;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(FlyingNodeProcessor.class)
public abstract class FlyNodeEvaluatorMixin extends NodeProcessor {

    @Inject(method = "getStart", at = @At("HEAD"))
    private void sable$init(final CallbackInfoReturnable<PathPoint> cir, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(this.mob);

        if (trackingSubLevel != null) {
            mobPosition.set(trackingSubLevel.logicalPose().transformPositionInverse(this.mob.position()));
        } else {
            mobPosition.set(this.mob.position());
        }
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getBlockY()I"))
    private int sable$redirectGetBlockY(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return MathHelper.floor(mobPosition.get().y);
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getX()D"))
    private double sable$redirectGetX(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().x;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getY()D"))
    private double sable$redirectGetY(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().y;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getZ()D"))
    private double sable$redirectGetZ(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().z;
    }

    /**
     * @author RyanH
     * @reason Work on sub-levels
     */
    @Overwrite
    private Iterable<BlockPos> iteratePathfindingStartNodeCandidatePositions(final MobEntity mob) {
        final AxisAlignedBB mobBounds = mob.getBoundingBox();
        final boolean small = mobBounds.getSize() < (double) 1.0F;

        final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(this.mob);

        Vector3d localPosition = this.mob.position();

        if (trackingSubLevel != null)
            localPosition = trackingSubLevel.logicalPose().transformPositionInverse(localPosition);

        final AxisAlignedBB localMobBounds = mob.getBoundingBox().move(localPosition.subtract(this.mob.position()));

        if (!small) {
            final int blockY = MathHelper.floor(localPosition.y);
            return List.of(BlockPos.containing(localMobBounds.minX, blockY, localMobBounds.minZ),
                    BlockPos.containing(localMobBounds.minX, blockY, localMobBounds.maxZ),
                    BlockPos.containing(localMobBounds.maxX, blockY, localMobBounds.minZ),
                    BlockPos.containing(localMobBounds.maxX, blockY, localMobBounds.maxZ));
        } else {
            final double xSize = Math.max(0.0F, (double) 1.1F - mobBounds.getXsize());
            final double ySize = Math.max(0.0F, (double) 1.1F - mobBounds.getYsize());
            final double zSize = Math.max(0.0F, (double) 1.1F - mobBounds.getZsize());
            final AxisAlignedBB localBounds = localMobBounds.inflate(xSize, ySize, zSize);
            return BlockPos.randomBetweenClosed(mob.getRandom(), 10, MathHelper.floor(localBounds.minX), MathHelper.floor(localBounds.minY), MathHelper.floor(localBounds.minZ), MathHelper.floor(localBounds.maxX), MathHelper.floor(localBounds.maxY), MathHelper.floor(localBounds.maxZ));
        }
    }
}
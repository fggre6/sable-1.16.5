package dev.ryanhcode.sable.mixin.entity.entities_in_blocks;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.crash.ReportedException;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow
    public abstract boolean isAlive();

    @Shadow
    public abstract AxisAlignedBB getBoundingBox();

    @Shadow
    protected abstract void onInsideBlock(BlockState blockState);

    @Inject(method = "checkInsideBlocks", at = @At("TAIL"))
    protected void checkInsideBlocks(final CallbackInfo ci) {
        final AxisAlignedBB bounds = this.getBoundingBox();

        final BoundingBox3d localBounds = new BoundingBox3d(bounds);
        for (final SubLevel intersecting : Sable.HELPER.getAllIntersecting(((Entity)(Object)this).level, new BoundingBox3d(bounds))) {
            localBounds.set(bounds);
            localBounds.transformInverse(intersecting.logicalPose(), localBounds);
            final BlockPos minPos = new BlockPos(localBounds.minX + 1.0E-7, localBounds.minY + 1.0E-7, localBounds.minZ + 1.0E-7);
            final BlockPos maxPos = new BlockPos(localBounds.maxX - 1.0E-7, localBounds.maxY - 1.0E-7, localBounds.maxZ - 1.0E-7);

            if (((Entity)(Object)this).level.hasChunksAt(minPos, maxPos)) {
                final BlockPos.Mutable mutableBlockPos = new BlockPos.Mutable();

                for (int i = minPos.getX(); i <= maxPos.getX(); i++) {
                    for (int j = minPos.getY(); j <= maxPos.getY(); j++) {
                        for (int k = minPos.getZ(); k <= maxPos.getZ(); k++) {
                            if (!this.isAlive()) {
                                return;
                            }

                            mutableBlockPos.set(i, j, k);
                            final BlockState blockState = ((Entity)(Object)this).level.getBlockState(mutableBlockPos);

                            try {
                                blockState.entityInside(((Entity)(Object)this).level, mutableBlockPos, (Entity) (Object) this);
                                this.onInsideBlock(blockState);
                            } catch (final Throwable var12) {
                                final CrashReport crashReport = CrashReport.forThrowable(var12, "Colliding entity with block");
                                final CrashReportCategory crashReportCategory = crashReport.addCategory("Block being collided with");
                                CrashReportCategory.populateBlockDetails(crashReportCategory, mutableBlockPos, blockState);
                                throw new net.minecraft.crash.ReportedException(crashReport);
                            }
                        }
                    }
                }
            }
        }
    }
}
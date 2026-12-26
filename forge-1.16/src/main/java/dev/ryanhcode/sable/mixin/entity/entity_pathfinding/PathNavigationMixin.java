package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.entity.pathfinding.PathExtension;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathNavigator;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Region;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;
import java.util.Set;

/**
 * 1.16.5 适配说明：
 * - createPath 签名没有 float followRange 参数，descriptor 为 (Ljava/util/Set;IZI)Lnet/minecraft/pathfinding/Path;，
 *   followRange 在方法内通过 Attributes.FOLLOW_RANGE 读取。
 * - resetStuckTimeout 在 1.16.5 为 private 方法，使用带占位实现的 @Shadow。
 * - BlockPos.containing(Vector3d) 与 Vector3i#getCenter 在 1.16.5 不存在，改用 new BlockPos / Vector3d.atCenterOf。
 * - 坐标变换统一使用 JOML 向量。
 */
@Mixin(PathNavigator.class)
public abstract class PathNavigationMixin {

    @Shadow(aliases = {"field_75515_a"})
    @Final
    protected MobEntity mob;
    @Shadow(aliases = {"field_75514_c"})
    @Nullable
    protected Path path;
    @Shadow(aliases = {"field_75513_b"})
    @Final
    protected World level;
    @Shadow(aliases = {"field_188564_r"})
    @Nullable
    private BlockPos targetPos;
    @Shadow(aliases = {"field_225468_r"})
    private int reachRange;
    @Shadow(aliases = {"field_179681_j"})
    @Final
    private PathFinder pathFinder;
    @Shadow(aliases = {"field_226334_s_"})
    private float maxVisitedNodesMultiplier;

    @Shadow(aliases = {"func_75485_k"})
    protected abstract boolean canUpdatePath();

    @Shadow(aliases = {"func_234113_e_"})
    private void resetStuckTimeout() {
        throw new AssertionError();
    }

    @Inject(method = "createPath(Ljava/util/Set;IZI)Lnet/minecraft/pathfinding/Path;", at = @At("HEAD"), cancellable = true)
    private void sable$createPath(final Set<BlockPos> globalSet, final int i, final boolean bl, final int j, final CallbackInfoReturnable<Path> cir) {
        SubLevelAccess trackingSubLevel = Sable.HELPER.getTrackingSubLevel(this.mob);

        final Iterator<BlockPos> iter = globalSet.iterator();
        while (trackingSubLevel == null && iter.hasNext()) {
            final BlockPos globalPos = iter.next();
            trackingSubLevel = Sable.HELPER.getContaining(this.level, globalPos);
        }

        if (trackingSubLevel != null) {
            if (globalSet.isEmpty()) {
                cir.setReturnValue(null);
            } else if (!this.canUpdatePath()) {
                cir.setReturnValue(null);
            } else if (this.path != null && !this.path.isDone() && globalSet.contains(this.targetPos)) {
                cir.setReturnValue(this.path);
            } else {
                final float followRange = (float) this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
                final Pose3dc pose = trackingSubLevel.logicalPose();
                final org.joml.Vector3d localMobPosition = pose.transformPositionInverse(JOMLConversion.toJOML(this.mob.position()));
                final BlockPos localMobBlockPosition = new BlockPos(localMobPosition.x, localMobPosition.y, localMobPosition.z);

                this.level.getProfiler().push("pathfind_sub_level");

                // turn global set to local
                final Set<BlockPos> localSet = new ObjectOpenHashSet<>();

                for (final BlockPos globalPos : globalSet) {
                    if (Sable.HELPER.getContaining(this.level, globalPos) == trackingSubLevel) {
                        localSet.add(globalPos);
                        continue;
                    }
                    final Vector3d globalPosVec = Vector3d.atCenterOf(globalPos);
                    final org.joml.Vector3d localPosVec = pose.transformPositionInverse(JOMLConversion.toJOML(globalPosVec));
                    localSet.add(new BlockPos(localPosVec.x, localPosVec.y, localPosVec.z));
                }

                final BlockPos blockPos = bl ? localMobBlockPosition.above() : localMobBlockPosition;
                final int k = (int) (followRange + (float) i);
                final Region pathNavigationRegion = new Region(this.level, blockPos.offset(-k, -k, -k), blockPos.offset(k, k, k));
                final Path newPath = this.pathFinder.findPath(pathNavigationRegion, this.mob, localSet, followRange, j, this.maxVisitedNodesMultiplier);
                this.level.getProfiler().pop();
                if (newPath != null && newPath.getTarget() != null) {
                    this.targetPos = newPath.getTarget();
                    this.reachRange = j;
                    this.resetStuckTimeout();
                    ((PathExtension) newPath).sable$setLocalPath(this.level, true);
                }

                cir.setReturnValue(newPath);
            }
        }
    }
}

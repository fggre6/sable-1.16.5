package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.GroundPathNavigator;
import net.minecraft.pathfinding.Path;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16.5 适配说明：
 * - getTrackingSubLevel 返回 SubLevelAccess（非 SubLevel）。
 * - BlockPos.containing(Vector3d) 不存在，使用 BlockPos 的 double 构造；坐标变换需要 JOML 向量。
 */
@Mixin(GroundPathNavigator.class)
public abstract class GroundPathNavigationMixin {

    @Shadow(aliases = {"func_179680_a"})
    public abstract Path createPath(BlockPos blockPos, int i);

    @Inject(method = "createPath(Lnet/minecraft/entity/Entity;I)Lnet/minecraft/pathfinding/Path;", at = @At("HEAD"), cancellable = true)
    private void sable$createPath(final Entity entity, final int i, final CallbackInfoReturnable<Path> cir) {
        final SubLevelAccess trackingSubLevel = Sable.HELPER.getTrackingSubLevel(entity);

        if (trackingSubLevel != null) {
            final org.joml.Vector3d localPos = trackingSubLevel.logicalPose()
                    .transformPositionInverse(JOMLConversion.toJOML(entity.position()));
            final BlockPos blockPos = new BlockPos(localPos.x, localPos.y, localPos.z);
            cir.setReturnValue(this.createPath(blockPos, i));
        }
    }
}

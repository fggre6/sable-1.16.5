package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.entity.pathfinding.PathExtension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.pathfinding.Path;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Path.class)
public class PathMixin implements PathExtension {

    @Unique
    private World sable$level;

    @Unique
    private boolean sable$project;

    @Inject(method = "getNextEntityPos", at = @At("RETURN"), cancellable = true)
    private void sable$getNextEntityPos(final Entity entity, final CallbackInfoReturnable<Vector3d> cir) {
        if (!this.sable$project) {
            return;
        }

        final org.joml.Vector3d result = Sable.HELPER.projectOutOfSubLevel(entity.level, cir.getReturnValue());
        cir.setReturnValue(JOMLConversion.toMojang(result));
    }

    @Inject(method = "getNextNodePos", at = @At("RETURN"), cancellable = true)
    private void sable$getNextNodePos(final CallbackInfoReturnable<BlockPos> cir) {
        if (!this.sable$project) {
            return;
        }

        final BlockPos blockPos = cir.getReturnValue();


        final SubLevelAccess subLevel = Sable.HELPER.getContaining(this.sable$level, blockPos);
        if (subLevel == null) {
            return;
        }

        final org.joml.Vector3d center = JOMLConversion.toJOML(new Vector3d(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5));
        final org.joml.Vector3d transformed = subLevel.logicalPose().transformPosition(center);
        final BlockPos global = new BlockPos(transformed.x, transformed.y, transformed.z);
        cir.setReturnValue(global);
    }

    @Inject(method = "getNodePos", at = @At("RETURN"), cancellable = true)
    private void sable$getNodePos(final int i, final CallbackInfoReturnable<BlockPos> cir) {
        if (!this.sable$project) {
            return;
        }

        final BlockPos blockPos = cir.getReturnValue();

        final SubLevelAccess subLevel = Sable.HELPER.getContaining(this.sable$level, blockPos);
        if (subLevel == null) {
            return;
        }

        final org.joml.Vector3d center = JOMLConversion.toJOML(new Vector3d(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5));
        final org.joml.Vector3d transformed = subLevel.logicalPose().transformPosition(center);
        final BlockPos global = new BlockPos(transformed.x, transformed.y, transformed.z);
        cir.setReturnValue(global);
    }

    @Override
    public void sable$setLocalPath(final World level, final boolean project) {
        this.sable$level = level;
        this.sable$project = project;
    }

}
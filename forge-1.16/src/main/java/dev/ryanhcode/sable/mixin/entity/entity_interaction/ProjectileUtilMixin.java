package dev.ryanhcode.sable.mixin.entity.entity_interaction;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileHelper;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;

@Mixin(ProjectileHelper.class)
public class ProjectileUtilMixin {

    @Redirect(method = "getEntityHitResult(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;D)Lnet/minecraft/util/math/EntityRayTraceResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/vector/Vector3d;distanceToSqr(Lnet/minecraft/util/math/vector/Vector3d;)D"))
    private static double sable$fixDistance(final Vector3d start, final Vector3d hitPos, @Local(argsOnly = true) final Entity source) {
        return Sable.HELPER.distanceSquaredWithSubLevels(source.level, JOMLConversion.toJOML(start), JOMLConversion.toJOML(hitPos));
    }

    @Redirect(method = "getEntityHitResult(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Lnet/minecraft/util/math/EntityRayTraceResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/vector/Vector3d;distanceToSqr(Lnet/minecraft/util/math/vector/Vector3d;)D"))
    private static double sable$fixDistance2(final Vector3d start, final Vector3d hitPos, @Local(argsOnly = true) final World level) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, JOMLConversion.toJOML(start), JOMLConversion.toJOML(hitPos));
    }

    @Redirect(method = "getEntityHitResult(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;D)Lnet/minecraft/util/math/EntityRayTraceResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/AxisAlignedBB;clip(Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;)Ljava/util/Optional;"))
    private static Optional<Vector3d> sable$getBoundingBox(final AxisAlignedBB toClip, final Vector3d start, final Vector3d end, @Local(argsOnly = true) final Entity source, @Local(ordinal = 2) final Entity clipping) {
        final SableCompanion helper = Sable.HELPER;
        return sable$getHitPosWithSublevels(source.level, toClip, start, end, (SubLevel) helper.getContaining(source.level, start),
                (SubLevel) helper.getContaining(clipping.level, clipping.position()));
    }

    @Redirect(method = "getEntityHitResult(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Lnet/minecraft/util/math/EntityRayTraceResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/AxisAlignedBB;clip(Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;)Ljava/util/Optional;"))
    private static Optional<Vector3d> sable$getBoundingBox2(final AxisAlignedBB toClip, final Vector3d start, final Vector3d end, @Local(argsOnly = true) final World level, @Local(ordinal = 2) final Entity clipping) {
        final SableCompanion helper = Sable.HELPER;
        return sable$getHitPosWithSublevels(level, toClip, start, end, (SubLevel) helper.getContaining(level, start),
                (SubLevel) helper.getContaining(clipping.level, clipping.position()));
    }

    @Unique
    private static @NotNull Optional<Vector3d> sable$getHitPosWithSublevels(final World level, final AxisAlignedBB toClip, Vector3d start, Vector3d end, final SubLevel sourceSubLevel, final SubLevel clippingSubLevel) {
        if (sourceSubLevel == clippingSubLevel) {
            return toClip.clip(start, end);
        }

        if (level instanceof LevelPoseProviderExtension) {
            final LevelPoseProviderExtension poseProvider = (LevelPoseProviderExtension) level;
            if (sourceSubLevel != null) {
                org.joml.Vector3d s = poseProvider.sable$getPose(sourceSubLevel).transformPosition(JOMLConversion.toJOML(start));
                org.joml.Vector3d e = poseProvider.sable$getPose(sourceSubLevel).transformPosition(JOMLConversion.toJOML(end));
                start = new Vector3d(s.x, s.y, s.z);
                end = new Vector3d(e.x, e.y, e.z);
            }

            if (clippingSubLevel != null) {
                org.joml.Vector3d s = poseProvider.sable$getPose(clippingSubLevel).transformPositionInverse(JOMLConversion.toJOML(start));
                org.joml.Vector3d e = poseProvider.sable$getPose(clippingSubLevel).transformPositionInverse(JOMLConversion.toJOML(end));
                start = new Vector3d(s.x, s.y, s.z);
                end = new Vector3d(e.x, e.y, e.z);
            }
        } else {
            if (sourceSubLevel != null) {
                org.joml.Vector3d s = sourceSubLevel.logicalPose().transformPosition(JOMLConversion.toJOML(start));
                org.joml.Vector3d e = sourceSubLevel.logicalPose().transformPosition(JOMLConversion.toJOML(end));
                start = new Vector3d(s.x, s.y, s.z);
                end = new Vector3d(e.x, e.y, e.z);
            }

            if (clippingSubLevel != null) {
                org.joml.Vector3d s = clippingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(start));
                org.joml.Vector3d e = clippingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(end));
                start = new Vector3d(s.x, s.y, s.z);
                end = new Vector3d(e.x, e.y, e.z);
            }
        }

        return toClip.clip(start, end);
    }
}
package dev.ryanhcode.sable.mixin.entity.entity_leashing;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MobEntity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MobRenderer.class)
public class EntityRendererMixin {

    @Redirect(method = "renderLeash", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getRopeHoldPosition(F)Lnet/minecraft/util/math/vector/Vector3d;"))
    private Vector3d sable$getRopeHoldPosition(final Entity instance, final float f, @Local(argsOnly = true, ordinal = 0) final MobEntity leashedEntity) {
        final ActiveSableCompanion helper = (ActiveSableCompanion) Sable.HELPER;
        final SubLevel leashedSubLevel = helper.getContaining(leashedEntity);

        final org.joml.Vector3d ropeHoldPosition = JOMLConversion.toJOML(instance.getRopeHoldPosition(f));
        final SubLevel holdingSubLevel = helper.getContaining(leashedEntity.level, ropeHoldPosition);

        if (holdingSubLevel != null) {
            holdingSubLevel.logicalPose().transformPosition(ropeHoldPosition);
        }

        if (leashedSubLevel != null) {
            leashedSubLevel.logicalPose().transformPositionInverse(ropeHoldPosition);
        }

        return JOMLConversion.toMojang(ropeHoldPosition);
    }

    @Redirect(method = "renderLeash", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getEyePosition(F)Lnet/minecraft/util/math/vector/Vector3d;"))
    private Vector3d sable$getEyePosition(final Entity instance, final float f, @Local(argsOnly = true, ordinal = 0) final MobEntity leashedEntity) {
        final ActiveSableCompanion helper = (ActiveSableCompanion) Sable.HELPER;
        final SubLevel leashedSubLevel = helper.getContaining(leashedEntity);

        final org.joml.Vector3d eyePosition = JOMLConversion.toJOML(instance.getEyePosition(f));
        final SubLevel holdingSubLevel = helper.getContaining(leashedEntity.level, eyePosition);

        if (holdingSubLevel != null) {
            holdingSubLevel.logicalPose().transformPosition(eyePosition);
        }

        if (leashedSubLevel != null) {
            leashedSubLevel.logicalPose().transformPositionInverse(eyePosition);
        }

        return JOMLConversion.toMojang(eyePosition);
    }
}

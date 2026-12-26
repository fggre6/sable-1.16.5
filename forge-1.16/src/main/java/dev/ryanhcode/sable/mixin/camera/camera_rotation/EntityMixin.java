package dev.ryanhcode.sable.mixin.camera.camera_rotation;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaterniond;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

@Mixin(Entity.class)
public abstract class EntityMixin  {

    @Inject(method = "calculateViewVector", at = @At("RETURN"), cancellable = true)
    public void sable$calculateViewVector(final float f, final float g, final CallbackInfoReturnable<Vector3d> cir) {
        final Function<SubLevel, Pose3dc> provider;

        if (((Entity)(Object)this).level instanceof LevelPoseProviderExtension) {
            final LevelPoseProviderExtension levelPoseProvider = (LevelPoseProviderExtension) ((Entity)(Object)this).level;
            provider = levelPoseProvider::sable$getPose;
        } else {
            provider = SubLevel::logicalPose;
        }

        final Quaterniond orientation = EntitySubLevelRotationHelper.getEntityOrientation((Entity) (Object) this, provider, 0.0f, EntitySubLevelRotationHelper.Type.CAMERA);

        if (orientation != null) {
            final Vector3d viewVector = cir.getReturnValue();
            cir.setReturnValue(JOMLConversion.toMojang(orientation.transform(JOMLConversion.toJOML(viewVector))));
        }
    }

}
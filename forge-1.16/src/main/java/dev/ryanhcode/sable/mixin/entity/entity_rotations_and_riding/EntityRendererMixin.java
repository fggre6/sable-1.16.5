package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Quaternion;
import org.joml.Quaterniond;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    // 1.16.5: EntityRendererManager#cameraOrientation returns net.minecraft.util.math.vector.Quaternion.
    // 1.16.5 has no Minecraft#getTimer(); use full partial tick for name-tag orientation lookup.
    @Redirect(method = "renderNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRendererManager;cameraOrientation()Lnet/minecraft/util/math/vector/Quaternion;"))
    private Quaternion sable$renderNameTag(final EntityRendererManager instance, @Local(argsOnly = true) final Entity entity) {
        if (!EntitySubLevelUtil.shouldKick(entity)) {
            return instance.cameraOrientation();
        }

        final Quaterniond orientation = EntitySubLevelRotationHelper.getEntityOrientation(entity, x -> ((ClientSubLevel) x).renderPose(), 1.0F, EntitySubLevelRotationHelper.Type.ENTITY);
        if (orientation == null) {
            return instance.cameraOrientation();
        }

        final Quaternion result = new Quaternion((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w());
        result.conj();
        result.mul(instance.cameraOrientation());
        return result;
    }

}

package dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;

import java.util.Optional;
import java.util.function.Function;

public class EntitySubLevelRotationHelper {

    public enum Type {
        CAMERA, ENTITY
    }

    public static boolean shouldCameraRotate() {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.options == null) {
            // Dedicated server: Minecraft#getInstance() has no client instance.
            return true;
        }
        return minecraft.options.getCameraType() != SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED;
    }

    /**
     * @return the current camera rotation quaternion from sub-level riding
     */
    @Nullable
    public static Quaterniond getEntityOrientation(final Entity cameraEntity,
                                                   final Function<SubLevelAccess, Pose3dc> poseProvider,
                                                   final float partialTicks,
                                                   final Type type) {
        final Quaterniond ridingOrientation = getSubLevelInheritedOrientation(cameraEntity, poseProvider, type);

        if (ridingOrientation != null) {
            return ridingOrientation;
        }

        final Quaterniondc entityOrientation = EntitySubLevelUtil.getCustomEntityOrientation(cameraEntity, partialTicks);

        if (entityOrientation != null) {
            return new Quaterniond(entityOrientation);
        }

        return null;
    }

    /**
     * @return the current camera rotation quaternion inherited from the sub-level being ridden
     */
    @Nullable
    public static Quaterniond getSubLevelInheritedOrientation(final Entity cameraEntity,
                                                              final Function<SubLevelAccess, Pose3dc> poseProvider,
                                                              final Type type) {
        if (cameraEntity == null) {
            return null;
        }

        if (type == Type.CAMERA && cameraEntity instanceof PlayerEntity
                && ((PlayerEntity) cameraEntity).isLocalPlayer() && !shouldCameraRotate()) {
            return null;
        }

        final SableCompanion helper = Sable.HELPER;
        if (cameraEntity instanceof LivingEntity && ((LivingEntity) cameraEntity).isSleeping()) {
            final LivingEntity livingEntity = (LivingEntity) cameraEntity;
            final Optional<BlockPos> sleepingPos = livingEntity.getSleepingPos();

            if (sleepingPos.isPresent()) {
                final BlockPos pos = sleepingPos.get();

                final SubLevelAccess subLevel = helper.getContaining(livingEntity.level, pos);
                if (subLevel instanceof ClientSubLevel) {
                    return new Quaterniond(((ClientSubLevel) subLevel).renderPose().orientation());
                }
            }
        }

        Entity entity = cameraEntity.getVehicle();
        if (entity == null) {
            if (cameraEntity instanceof PlayerEntity) {
                return null;
            } else if (helper.getContaining(cameraEntity) != null) {
                entity = cameraEntity;
            } else {
                return null;
            }
        }

        final SubLevelAccess subLevel = helper.getContaining(entity);
        if (subLevel == null) {
            return null;
        }

        return new Quaterniond(poseProvider.apply(subLevel).orientation());
    }

}

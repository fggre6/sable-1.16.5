package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.tracks;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.track.TrackTargetingClient;
import dev.engine_room.flywheel.lib.transform.PoseTransformStack;
import dev.engine_room.flywheel.lib.transform.Translate;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TrackTargetingClient.class)
public class TrackTargetingClientMixin {

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/lib/transform/PoseTransformStack;translate(Lnet/minecraft/world/phys/Vector3d;)Ldev/engine_room/flywheel/lib/transform/Translate;"))
    private static Translate sable$manipulateMatrixStack(final PoseTransformStack instance,
                                                         final Vector3d vec3,
                                                         @Local(ordinal = 0) final Minecraft minecraft, @Local(ordinal = 0) final BlockPos pos,
                                                         @Local(argsOnly = true) final Vector3d camera) {
        final ClientWorld level = minecraft.level;
        final SubLevel subLevel = Sable.HELPER.getContaining(level, pos);

        if (subLevel instanceof ClientSubLevel) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
            final Pose3dc renderPose = clientSubLevel.renderPose();
            final Vector3d renderPos = renderPose.transformPosition(Vector3d.atLowerCornerOf(pos));
            final Quaternionf renderOrientation = new Quaternionf(renderPose.orientation());
            return instance.translate(renderPos.x() - camera.x(), renderPos.y() - camera.y(), renderPos.z() - camera.z()).rotate(renderOrientation);
        }

        return instance.translate(vec3);
    }

}
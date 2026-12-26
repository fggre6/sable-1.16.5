package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.behaviour_compatibility.harvester_block_entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlockEntity;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterRenderer;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.harvester.HarvesterLerpedSpeed;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.util.Direction;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HarvesterRenderer.class)
public class HarvesterRendererMixin {

    @WrapOperation(method = "renderSafe(Lcom/simibubi/create/content/contraptions/actors/harvester/HarvesterBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/actors/harvester/HarvesterRenderer;transform(Lnet/minecraft/world/level/World;Lnet/minecraft/core/Direction;Lnet/createmod/catnip/render/SuperByteBuffer;FLnet/minecraft/world/phys/Vector3d;)V"))
    public void sable$smoothSpeed(final World world, final Direction facing, final SuperByteBuffer superBuffer, final float speed, final Vector3d pivot, final Operation<Void> original, @Local final HarvesterBlockEntity be, @Local final float pt) {
        if (be.getAnimatedSpeed() != 0) {
            original.call(world, facing, superBuffer, speed, pivot);
        } else { // use our own transformation
            final float originOffset = 1.0f / 16.0f;
            final Vector3d rotOffset = new Vector3d(0, pivot.y * originOffset, pivot.z * originOffset);

            superBuffer.rotateCentered(AngleHelper.rad(AngleHelper.horizontalAngle(facing)), Direction.UP)
                    .translate(rotOffset.x, rotOffset.y, rotOffset.z)
                    .rotate(AngleHelper.rad(-((HarvesterLerpedSpeed) be).sable$getLerpedFloat().getValue(pt)), Direction.WEST)
                    .translate(-rotOffset.x, -rotOffset.y, -rotOffset.z);
        }
    }
}
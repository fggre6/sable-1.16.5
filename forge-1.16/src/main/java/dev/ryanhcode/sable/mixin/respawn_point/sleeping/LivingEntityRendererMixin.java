package dev.ryanhcode.sable.mixin.respawn_point.sleeping;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.vector.Quaternion;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(LivingRenderer.class)
public class LivingEntityRendererMixin {

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getBedOrientation()Lnet/minecraft/util/Direction;"))
    private void sable$setupRotations(final LivingEntity livingEntity, final float f, final float g, final MatrixStack poseStack, final IRenderTypeBuffer multiBufferSource, final int i, final CallbackInfo ci) {
        if (livingEntity.getBedOrientation() == null) {
            return;
        }

        final Optional<BlockPos> sleepingPos = livingEntity.getSleepingPos();

        if (sleepingPos.isPresent()) {
            final BlockPos blockPos = sleepingPos.get();

            final SubLevelAccess subLevel = Sable.HELPER.getContaining(livingEntity.level, blockPos);

            if (subLevel instanceof ClientSubLevel) {
                final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
                final Quaterniondc orientation = clientSubLevel.renderPose().orientation();
                final Quaternion quat = new Quaternion((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w());
                quat.conj();
                poseStack.mulPose(quat);
            }
        }
    }

}
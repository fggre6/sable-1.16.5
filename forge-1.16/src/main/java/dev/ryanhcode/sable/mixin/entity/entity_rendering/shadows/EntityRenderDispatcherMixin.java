package dev.ryanhcode.sable.mixin.entity.entity_rendering.shadows;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import dev.ryanhcode.sable.mixinhelpers.entity.entity_rendering.shadows.SubLevelEntityShadowRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.minecraft.world.IWorldReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Render shadows on sub-levels
 */
@Mixin(EntityRendererManager.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "renderShadow", at = @At("TAIL"))
    private static void sable$renderShadowsOnSubLevels(final MatrixStack poseStack,
                                                       final IRenderTypeBuffer multiBufferSource,
                                                       final Entity entity,
                                                       final float f,
                                                       final float g,
                                                       final IWorldReader levelReader,
                                                       final float shadowRadius,
                                                       final CallbackInfo ci,
                                                       @Local(ordinal = 0) final MatrixStack.Entry pose,
                                                       @Local(ordinal = 0) final IVertexBuilder vertexConsumer) {
        SubLevelEntityShadowRenderer.renderEntityShadowOnSubLevels(entity, f, g, shadowRadius, vertexConsumer, pose);
    }

}
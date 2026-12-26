package dev.ryanhcode.sable.mixin.dynamic_directional_shading;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.util.Direction;
import net.minecraft.world.IBlockDisplayReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockModelRenderer.class)
public class ModelBlockRendererMixin {

    @ModifyVariable(method = "putQuadData", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private IVertexBuilder sable$modifyConsumer(final IVertexBuilder value) {
        return value;
    }

    @WrapOperation(method = "renderModelFaceFlat", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/IBlockDisplayReader;getShade(Lnet/minecraft/util/Direction;Z)F"))
    public float getShade(final IBlockDisplayReader instance, final Direction direction, final boolean cull, final Operation<Float> original) {
        return original.call(instance, direction, cull);
    }
}

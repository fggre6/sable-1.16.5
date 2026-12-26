package dev.ryanhcode.sable.forge.platform;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import dev.ryanhcode.sable.platform.SableSubLevelRenderPlatform;
import dev.ryanhcode.sable.sublevel.render.vanilla.SingleBlockSubLevelWrapper;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;

import java.util.List;
import java.util.Random;

public class SableSubLevelRenderPlatformImpl implements SableSubLevelRenderPlatform {

    @Override
    public void tesselateBlock(
            final SingleBlockSubLevelWrapper blockAndTintGetter,
            final IBakedModel bakedModel,
            final BlockState blockState,
            final BlockPos pos,
            final MatrixStack matrixStack,
            final IVertexBuilder vertexBuilder,
            final Random random,
            final long seed,
            final int packedOverlay,
            final RenderType renderType) {
        // 1.16.5: Use the vanilla block renderer without model data
        net.minecraft.client.Minecraft.getInstance().getBlockRenderer().getModelRenderer()
                .tesselateWithoutAO(blockAndTintGetter, bakedModel, blockState, pos, matrixStack, vertexBuilder, true, random, seed, packedOverlay);
    }

    @Override
    public List<RenderType> getRenderLayers(
            final SingleBlockSubLevelWrapper blockAndTintGetter,
            final IBakedModel bakedModel,
            final BlockState blockState,
            final BlockPos pos,
            final Random random) {
        // 1.16.5: Return all chunk render types as fallback
        return net.minecraft.client.renderer.RenderType.chunkBufferLayers();
    }

    @Override
    public void tryAddFlywheelVisual(final TileEntity blockEntity) {
        // No Flywheel compat for 1.16.5 Forge
    }
}

package dev.ryanhcode.sable.platform;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.sublevel.render.vanilla.SingleBlockSubLevelWrapper;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

@ApiStatus.Internal
public interface SableSubLevelRenderPlatform {
    SableSubLevelRenderPlatform INSTANCE = SablePlatformUtil.load(SableSubLevelRenderPlatform.class);

    void tesselateBlock(
            final SingleBlockSubLevelWrapper blockAndTintGetter,
            final IBakedModel bakedModel,
            final BlockState blockState,
            final BlockPos pos,
            final MatrixStack matrixStack,
            final IVertexBuilder vertexBuilder,
            final Random random,
            final long seed,
            final int packedOverlay,
            final @Nullable RenderType renderType);

    List<RenderType> getRenderLayers(
            final SingleBlockSubLevelWrapper blockAndTintGetter,
            final IBakedModel bakedModel,
            final BlockState blockState,
            final BlockPos pos,
            final Random random);

    void tryAddFlywheelVisual(final TileEntity blockEntity);
}

package dev.ryanhcode.sable.mixinhelpers.sublevel_render.vanilla;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderTypeBuffers;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.renderer.DestroyBlockProgress;
import net.minecraft.tileentity.TileEntity;

import java.util.SortedSet;

public class VanillaSubLevelBlockEntityRenderer implements SubLevelRenderDispatcher.BlockEntityRenderer {

    private final TileEntityRendererDispatcher blockEntityRenderDispatcher;
    private final RenderTypeBuffers renderBuffers;
    private final Long2ObjectMap<SortedSet<DestroyBlockProgress>> destructionProgress;

    public VanillaSubLevelBlockEntityRenderer(final TileEntityRendererDispatcher blockEntityRenderDispatcher, final RenderTypeBuffers renderBuffers, final Long2ObjectMap<SortedSet<DestroyBlockProgress>> destructionProgress) {
        this.blockEntityRenderDispatcher = blockEntityRenderDispatcher;
        this.renderBuffers = renderBuffers;
        this.destructionProgress = destructionProgress;
    }

    @Override
    public TileEntityRendererDispatcher getBlockEntityRenderDispatcher() {
        return this.blockEntityRenderDispatcher;
    }

    @Override
    public void renderSingleBE(final TileEntity blockEntity, final MatrixStack poseStack, final float partialTick, final double cameraX, final double cameraY, final double cameraZ) {
        final BlockPos pos = blockEntity.getBlockPos();
        IRenderTypeBuffer source = this.renderBuffers.bufferSource();

        poseStack.pushPose();
        poseStack.translate((double) pos.getX() - cameraX, (double) pos.getY() - cameraY, (double) pos.getZ() - cameraZ);

        this.blockEntityRenderDispatcher.render(blockEntity, partialTick, poseStack, source);

        poseStack.popPose();
    }
}

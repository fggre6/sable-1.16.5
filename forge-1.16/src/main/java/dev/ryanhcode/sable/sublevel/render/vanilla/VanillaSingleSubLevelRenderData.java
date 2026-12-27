package dev.ryanhcode.sable.sublevel.render.vanilla;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.platform.SableSubLevelRenderPlatform;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockRenderType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.*;

import java.util.List;
import java.util.Objects;

/**
 * A renderer and view area for a {@link dev.ryanhcode.sable.sublevel.SubLevel}.
 */
public class VanillaSingleSubLevelRenderData implements SubLevelRenderData {

    private static final java.util.Random RANDOM = new java.util.Random();
    private static final SingleBlockSubLevelWrapper LEVEL_WRAPPER = new SingleBlockSubLevelWrapper();
    private static final Matrix4f TRANSFORM = new Matrix4f();
    private static final Vector3d CENTER_OF_ROT = new Vector3d();
    // 1.16.5: MC Matrix4f for MatrixStack operations (JOML matrices need conversion)
    private static final net.minecraft.util.math.vector.Matrix4f MC_MODEL_VIEW = new net.minecraft.util.math.vector.Matrix4f();
    private static final net.minecraft.util.math.vector.Matrix4f MC_TRANSFORM = new net.minecraft.util.math.vector.Matrix4f();

    /**
     * The sub-level this renderer is for
     */
    private final ClientSubLevel subLevel;

    /**
     * The cached block state for single block rendering
     */
    private BlockState singleBlockState = null;

    /**
     * The cached block position for single block rendering
     */
    private BlockPos singleBlockPos = null;

    /**
     * The cached block seed for single block rendering
     */
    private long singleBlockSeed = 42L;

    /**
     * The cached block entity position for single block rendering
     */
    private TileEntity singleBlockEntity = null;
    private boolean singleBlockEntityGlobal = false;

    /**
     * Creates a new renderer for the given sub-level
     *
     * @param subLevel the sub-level to render
     */
    public VanillaSingleSubLevelRenderData(final ClientSubLevel subLevel) {
        this.subLevel = subLevel;
        this.rebuild();
    }

    private <E extends TileEntity> void handleBlockEntity(@Nullable final E blockEntity) {
        if (Objects.equals(this.singleBlockEntity, blockEntity)) {
            return;
        }

        if (blockEntity == null) {
            this.removeBlockEntity();
            return;
        }

        final TileEntityRenderer<E> blockEntityRenderer = TileEntityRendererDispatcher.instance.getRenderer(blockEntity);
        if (blockEntityRenderer == null) {
            this.removeBlockEntity();
            return;
        }

        this.singleBlockEntity = blockEntity;
        // 1.16.5: shouldRenderOffScreen may not exist - defaulting to false
        this.singleBlockEntityGlobal = false;
    }

    private void removeBlockEntity() {
        if (this.singleBlockEntity != null && this.singleBlockEntityGlobal) {
            // 1.16.5: updateGlobalBlockEntities doesn't exist - no global block entity management
            // TODO: Re-implement global block entity handling for 1.16.5
        }
        this.singleBlockEntity = null;
        this.singleBlockEntityGlobal = false;
    }

    public void renderSingleBlock(final RenderType layer, final IVertexBuilder consumer, final Matrix4f modelView, final double camX, final double camY, final double camZ) {
        final Minecraft client = Minecraft.getInstance();
        if (this.singleBlockState.isAir()) {
            this.rebuild();
        }

        if (this.singleBlockState.getRenderShape() != BlockRenderType.MODEL) {
            return;
        }

        final IBakedModel bakedModel = client.getBlockRenderer().getBlockModel(this.singleBlockState);
        final Pose3dc renderPose = this.subLevel.renderPose();
        final Vector3dc renderPos = renderPose.position();
        LEVEL_WRAPPER.setup(this.subLevel.getLevel(), renderPos.x(), renderPos.y(), renderPos.z(), this.singleBlockPos, this.singleBlockState);

        RANDOM.setSeed(this.singleBlockSeed);
        final List<RenderType> renderLayers = SableSubLevelRenderPlatform.INSTANCE.getRenderLayers(LEVEL_WRAPPER, bakedModel, this.singleBlockState, this.singleBlockPos, RANDOM);
        if (!renderLayers.contains(layer)) {
            LEVEL_WRAPPER.clear();
            return;
        }

        final MatrixStack stack = new MatrixStack();

        // These NEED to be here because renderPos is mutated below
        final double renderX = renderPos.x();
        final double renderY = renderPos.y();
        final double renderZ = renderPos.z();
        {
            final Quaterniondc renderRot = renderPose.orientation();
            final Vector3d renderCOR = renderRot.transform(CENTER_OF_ROT.set(renderPose.rotationPoint()).sub(this.singleBlockPos.getX(), this.singleBlockPos.getY(), this.singleBlockPos.getZ()));

            renderCOR.negate().add(renderX, renderY, renderZ);

            final Matrix4f transform = TRANSFORM.identity();

            // convert the camera pos to local to the origin / rotated
            transform.translate((float) (renderCOR.x() - camX), (float) (renderCOR.y() - camY), (float) (renderCOR.z() - camZ));
            transform.rotate(new Quaternionf(renderRot));

            // 1.16.5: Convert JOML Matrix4f to MC Matrix4f for MatrixStack operations
            // JOML and MC Matrix4f field (row,col) conventions are transposed: MC.mRC = joml.mCR.
            MC_MODEL_VIEW.m00 = modelView.m00();
            MC_MODEL_VIEW.m01 = modelView.m10();
            MC_MODEL_VIEW.m02 = modelView.m20();
            MC_MODEL_VIEW.m03 = modelView.m30();
            MC_MODEL_VIEW.m10 = modelView.m01();
            MC_MODEL_VIEW.m11 = modelView.m11();
            MC_MODEL_VIEW.m12 = modelView.m21();
            MC_MODEL_VIEW.m13 = modelView.m31();
            MC_MODEL_VIEW.m20 = modelView.m02();
            MC_MODEL_VIEW.m21 = modelView.m12();
            MC_MODEL_VIEW.m22 = modelView.m22();
            MC_MODEL_VIEW.m23 = modelView.m32();
            MC_MODEL_VIEW.m30 = modelView.m03();
            MC_MODEL_VIEW.m31 = modelView.m13();
            MC_MODEL_VIEW.m32 = modelView.m23();
            MC_MODEL_VIEW.m33 = modelView.m33();

            MC_TRANSFORM.m00 = transform.m00();
            MC_TRANSFORM.m01 = transform.m10();
            MC_TRANSFORM.m02 = transform.m20();
            MC_TRANSFORM.m03 = transform.m30();
            MC_TRANSFORM.m10 = transform.m01();
            MC_TRANSFORM.m11 = transform.m11();
            MC_TRANSFORM.m12 = transform.m21();
            MC_TRANSFORM.m13 = transform.m31();
            MC_TRANSFORM.m20 = transform.m02();
            MC_TRANSFORM.m21 = transform.m12();
            MC_TRANSFORM.m22 = transform.m22();
            MC_TRANSFORM.m23 = transform.m32();
            MC_TRANSFORM.m30 = transform.m03();
            MC_TRANSFORM.m31 = transform.m13();
            MC_TRANSFORM.m32 = transform.m23();
            MC_TRANSFORM.m33 = transform.m33();

            // 1.16.5: MC Matrix4f.multiply() modifies in place; pose = pose * modelView * transform
            stack.last().pose().multiply(MC_MODEL_VIEW);
            stack.last().pose().multiply(MC_TRANSFORM);

            // 1.16.5: Set normal matrix from transform's rotation part (rotation matrices are orthogonal: inverse = transpose)
            final net.minecraft.util.math.vector.Matrix3f mcNormal = stack.last().normal();
            mcNormal.m00 = transform.m00();
            mcNormal.m01 = transform.m01();
            mcNormal.m02 = transform.m02();
            mcNormal.m10 = transform.m10();
            mcNormal.m11 = transform.m11();
            mcNormal.m12 = transform.m12();
            mcNormal.m20 = transform.m20();
            mcNormal.m21 = transform.m21();
            mcNormal.m22 = transform.m22();
        }

        SableSubLevelRenderPlatform.INSTANCE.tesselateBlock(LEVEL_WRAPPER, bakedModel, this.singleBlockState, this.singleBlockPos, stack, consumer, RANDOM, this.singleBlockSeed, OverlayTexture.NO_OVERLAY, layer);
        LEVEL_WRAPPER.clear();
    }

    public @Nullable TileEntity getRenderBlockEntity() {
        if (this.singleBlockState.isAir()) {
            this.rebuild();
        }
        return this.singleBlockEntity;
    }

    @Override
    public void rebuild() {
        final BoundingBox3ic bounds = this.subLevel.getPlot().getBoundingBox();
        final BlockPos pos = new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ());

        // Read from plot's chunk, not the main world (plot chunks are not in the main world's chunk manager)
        final net.minecraft.util.math.ChunkPos chunkPos = new net.minecraft.util.math.ChunkPos(pos);
        final dev.ryanhcode.sable.sublevel.plot.LevelPlot plot = this.subLevel.getPlot();
        final net.minecraft.world.chunk.Chunk chunk = plot.getChunk(plot.toLocal(chunkPos));
        final BlockState blockState = chunk != null ? chunk.getBlockState(pos) : net.minecraft.block.Blocks.AIR.defaultBlockState();

        Sable.LOGGER.info("[DEBUG-REBUILD-SINGLE] subLevel plot=({}, {}), boundsPos=({}, {}, {}), plotChunk={}, blockState={}, isAir={}",
                plot.plotPos.x, plot.plotPos.z,
                pos.getX(), pos.getY(), pos.getZ(),
                chunk != null ? "EXISTS" : "NULL",
                blockState,
                blockState.isAir());

        this.singleBlockState = blockState;
        this.singleBlockPos = pos;
        this.singleBlockSeed = pos.asLong();

        this.handleBlockEntity(blockState.hasTileEntity() ? (chunk != null ? chunk.getBlockEntity(pos) : null) : null);

        if (this.singleBlockEntity != null) {
            SableSubLevelRenderPlatform.INSTANCE.tryAddFlywheelVisual(this.singleBlockEntity);
        }
    }

    @Override
    public void compileSections(final Object chunkUpdates, final Object renderRegionCache, final ActiveRenderInfo camera) {
    }

    @Override
    public int getVisibleSectionCount() {
        return 1;
    }

    @Override
    public ClientSubLevel getSubLevel() {
        return this.subLevel;
    }

    @Override
    public void setDirty(final int x, final int y, final int z, final boolean playerChanged) {
        this.rebuild();
    }

    @Override
    public boolean isSectionCompiled(final int x, final int y, final int z) {
        return true;
    }

    @Override
    public void close() {
        this.removeBlockEntity();
    }
}
package dev.ryanhcode.sable.sublevel.render.dispatcher;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.index.SableTags;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.mixinterface.dynamic_directional_shading.ModelBlockRendererCacheExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.client.shader.ShaderInstance;
import net.minecraft.client.shader.ShaderUniform;
import net.minecraft.util.math.BlockPos;
import net.minecraft.resources.IResourceManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class VanillaSubLevelRenderDispatcher implements SubLevelRenderDispatcher {

    private final LinkedHashSet<RenderType> singleBlockLayers;

    public VanillaSubLevelRenderDispatcher() {
        this.singleBlockLayers = new LinkedHashSet<>();
    }

    public static void setupDynamicEffects(final ShaderInstance shader, final boolean onSubLevel, final boolean upload) {
        if (shader == null) {
            return;
        }
        final ShaderUniform sableEnableNormalLighting = shader.getUniform("SableEnableNormalLighting");
        final ShaderUniform sableEnableSkyLightShadows = shader.getUniform("SableEnableSkyLightShadows");

        if (sableEnableNormalLighting != null) {
            sableEnableNormalLighting.set(onSubLevel ? 1.0F : 0.0F);
            if (upload) {
                sableEnableNormalLighting.upload();
            }
        }

        if (sableEnableSkyLightShadows != null) {
            sableEnableSkyLightShadows.set(onSubLevel ? 0.0F : 1.0F);
            if (upload) {
                sableEnableSkyLightShadows.upload();
            }
        }

        final ShaderUniform sableSkyLightScale = shader.getUniform("SableSkyLightScale");

        if (sableSkyLightScale != null) {
            sableSkyLightScale.set(1.0f);
            if (upload) {
                sableSkyLightScale.upload();
            }
        }
    }

    /**
     * Checks if this sub-level is a single block, and therefore can use simpler batched rendering
     */
    public static boolean isSingleBlock(final ClientSubLevel subLevel) {
        final BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
        final boolean isSingle = bounds != null && bounds.minX() == bounds.maxX() && bounds.minY() == bounds.maxY() && bounds.minZ() == bounds.maxZ();
        if (!isSingle) {
            return false;
        }

        final BlockState blockState = subLevel.getLevel().getBlockState(new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()));
        return !blockState.is(SableTags.ALWAYS_CHUNK_RENDERING);
    }

    @Override
    public void onResourceManagerReload(@NotNull final IResourceManager resourceManager) {
    }

    @Override
    public SubLevelRenderData resize(final ClientSubLevel subLevel, final SubLevelRenderData renderData) {
        if (renderData == null) {
            final SubLevelRenderData data = this.createRenderData(subLevel);
            if (data instanceof VanillaChunkedSubLevelRenderData) {
                data.compileSections(null, null, Minecraft.getInstance().gameRenderer.getMainCamera());
            }
            return data;
        }

        if (renderData instanceof VanillaSingleSubLevelRenderData ^ isSingleBlock(subLevel)) {
            renderData.close();

            final SubLevelRenderData data = this.createRenderData(subLevel);
            if (data instanceof VanillaChunkedSubLevelRenderData) {
                data.compileSections(null, null, Minecraft.getInstance().gameRenderer.getMainCamera());
            }

            return data;
        }

        if (renderData instanceof VanillaChunkedSubLevelRenderData) {
            final VanillaChunkedSubLevelRenderData chunkedRenderData = (VanillaChunkedSubLevelRenderData) renderData;
            chunkedRenderData.resize();
            chunkedRenderData.compileSections(null, null, Minecraft.getInstance().gameRenderer.getMainCamera());
        }
        return renderData;
    }

    @Override
    public SubLevelRenderData createRenderData(final ClientSubLevel subLevel) {
        if (isSingleBlock(subLevel)) {
            return new VanillaSingleSubLevelRenderData(subLevel);
        }

        final net.minecraft.client.renderer.chunk.ChunkRenderDispatcher sectionRenderDispatcher = Minecraft.getInstance().levelRenderer.chunkRenderDispatcher;
        return new VanillaChunkedSubLevelRenderData(subLevel, sectionRenderDispatcher);
    }

    @Override
    public void updateCulling(final Iterable<ClientSubLevel> sublevels, final double cameraX, final double cameraY, final double cameraZ, final ClippingHelper clippingHelper, final boolean isSpectator) {
        // TODO
    }

    @Override
    public void renderSectionLayer(final Iterable<ClientSubLevel> sublevels, final RenderType renderType, final ShaderInstance shader, final double cameraX, final double cameraY, final double cameraZ, final Matrix4f modelView, final Matrix4f projection, final float partialTicks) {
        VanillaSubLevelRenderDispatcher.setupDynamicEffects(shader, true, true);

        for (final ClientSubLevel sublevel : sublevels) {
            final SubLevelRenderData data = sublevel.getRenderData();

            if (data == null) {
                continue;
            }

            // We'll render the single block sub-levels in a pass afterward
            if (!(data instanceof VanillaChunkedSubLevelRenderData)) {
                this.singleBlockLayers.add(renderType);
                continue;
            }

            final VanillaChunkedSubLevelRenderData chunkedRenderData = (VanillaChunkedSubLevelRenderData) data;
            chunkedRenderData.renderChunkedSubLevel(renderType, shader, modelView, cameraX, cameraY, cameraZ);
        }

        VanillaSubLevelRenderDispatcher.setupDynamicEffects(shader, false, false);
    }

    @Override
    public void renderAfterSections(final Iterable<ClientSubLevel> sublevels, final double cameraX, final double cameraY, final double cameraZ, final Matrix4f modelView, final Matrix4f projection, final float partialTicks) {
        // 1.16.5: renderChunkLayer injection is unreliable due to refmap issues.
        // Instead, iterate all chunk buffer layers here and call renderSectionLayer for each.
        // 1.16.5 uses the fixed-function pipeline: RenderType.setupRenderState() never calls
        // ShaderInstance.apply(), so SableShaderStorage.getCurrent() is normally null. Do not
        // gate the chunked sub-level pass on a shader; renderSectionLayer handles shader == null.
        final ShaderInstance shader = dev.ryanhcode.sable.sublevel.render.SableShaderStorage.getCurrent();
        for (final RenderType layer : RenderType.chunkBufferLayers()) {
            layer.setupRenderState();
            DefaultVertexFormats.BLOCK.setupBufferState(0L);
            this.renderSectionLayer(sublevels, layer, shader, cameraX, cameraY, cameraZ, modelView, projection, partialTicks);
            DefaultVertexFormats.BLOCK.clearBufferState();
            layer.clearRenderState();
        }

        if (this.singleBlockLayers.isEmpty()) {
            return;
        }

        final ModelBlockRendererCacheExtension ext = (ModelBlockRendererCacheExtension) BlockModelRenderer.CACHE.get();
        ext.sable$setOnSubLevel(true);

        for (final RenderType layer : this.singleBlockLayers) {
            final BufferBuilder consumer = Tessellator.getInstance().getBuilder();
            consumer.begin(7, DefaultVertexFormats.BLOCK); // 7 = GL_QUADS

            for (final ClientSubLevel sublevel : sublevels) {
                final SubLevelRenderData data = sublevel.getRenderData();

                if (!(data instanceof VanillaSingleSubLevelRenderData)) {
                    continue;
                }

                final VanillaSingleSubLevelRenderData singleRenderData = (VanillaSingleSubLevelRenderData) data;
                singleRenderData.renderSingleBlock(layer, consumer, modelView, cameraX, cameraY, cameraZ);
            }

            consumer.end();
            layer.setupRenderState();

            // Draw using VertexBuffer
            final VertexBuffer vbo = new VertexBuffer(DefaultVertexFormats.BLOCK);
            vbo.upload(consumer);
            vbo.bind();
            final net.minecraft.util.math.vector.Matrix4f drawMatrix = new net.minecraft.util.math.vector.Matrix4f();
            drawMatrix.setIdentity();
            vbo.draw(drawMatrix, 7); // 7 = GL_QUADS
            VertexBuffer.unbind();
            vbo.close();

            layer.clearRenderState();
        }

        ext.sable$setOnSubLevel(false);

        this.singleBlockLayers.clear();
    }

    @Override
    public void renderBlockEntities(final Iterable<ClientSubLevel> sublevels, final BlockEntityRenderer blockEntityRenderer, final double cameraX, final double cameraY, final double cameraZ, final float partialTick) {
        final Vector3f cameraPosition = new Vector3f();
        final org.joml.Vector3d chunkOffset = new org.joml.Vector3d();
        final Matrix4f transformation = new Matrix4f();
        final Matrix4f transformationInverse = new Matrix4f();
        final BlockEntityRenderDispatcherExtension dispatcher = (BlockEntityRenderDispatcherExtension) blockEntityRenderer.getBlockEntityRenderDispatcher();
        final com.mojang.blaze3d.matrix.MatrixStack matrices = new com.mojang.blaze3d.matrix.MatrixStack();
        final net.minecraft.util.math.vector.Matrix4f mcTransformation = new net.minecraft.util.math.vector.Matrix4f();

        for (final ClientSubLevel sublevel : sublevels) {
            final SubLevelRenderData data = sublevel.getRenderData();

            sublevel.renderPose().rotationPoint().negate(chunkOffset.zero());
            data.getTransformation(cameraX, cameraY, cameraZ, transformation);

            transformation.invert(transformationInverse).transformPosition(cameraPosition.zero());
            dispatcher.sable$setCameraPosition(new Vector3d(cameraPosition.x - chunkOffset.x(), cameraPosition.y - chunkOffset.y(), cameraPosition.z - chunkOffset.z()));

            // 1.16.5: Copy joml Matrix4f to MC Matrix4f
            mcTransformation.m00 = transformation.m00();
            mcTransformation.m01 = transformation.m01();
            mcTransformation.m02 = transformation.m02();
            mcTransformation.m03 = transformation.m03();
            mcTransformation.m10 = transformation.m10();
            mcTransformation.m11 = transformation.m11();
            mcTransformation.m12 = transformation.m12();
            mcTransformation.m13 = transformation.m13();
            mcTransformation.m20 = transformation.m20();
            mcTransformation.m21 = transformation.m21();
            mcTransformation.m22 = transformation.m22();
            mcTransformation.m23 = transformation.m23();
            mcTransformation.m30 = transformation.m30();
            mcTransformation.m31 = transformation.m31();
            mcTransformation.m32 = transformation.m32();
            mcTransformation.m33 = transformation.m33();
            matrices.last().pose().multiply(mcTransformation);

            if (data instanceof VanillaChunkedSubLevelRenderData) {
                final VanillaChunkedSubLevelRenderData chunkedRenderData = (VanillaChunkedSubLevelRenderData) data;
                for (final net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.ChunkRender renderSection : chunkedRenderData.allRenderSections()) {
                    final List<TileEntity> blockEntities = renderSection.getCompiledChunk().getRenderableBlockEntities();
                    if (!blockEntities.isEmpty()) {
                        blockEntityRenderer.renderBlockEntities(blockEntities, matrices, partialTick, -chunkOffset.x(), -chunkOffset.y(), -chunkOffset.z());
                    }
                }
            } else if (data instanceof VanillaSingleSubLevelRenderData) {
                final VanillaSingleSubLevelRenderData singleRenderData = (VanillaSingleSubLevelRenderData) data;
                final TileEntity renderBlockEntity = singleRenderData.getRenderBlockEntity();
                if (renderBlockEntity != null) {
                    blockEntityRenderer.renderSingleBE(renderBlockEntity, matrices, partialTick, -chunkOffset.x(), -chunkOffset.y(), -chunkOffset.z());
                }
            }
        }

        dispatcher.sable$setCameraPosition(null);
    }

    @Override
    public void addDebugInfo(final Consumer<String> consumer) {
    }

    @Override
    public void free() {
    }
}

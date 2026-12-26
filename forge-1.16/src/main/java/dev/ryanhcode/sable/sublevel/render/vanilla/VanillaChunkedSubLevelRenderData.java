package dev.ryanhcode.sable.sublevel.render.vanilla;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixin.sublevel_render.RenderSectionAccessor;
import dev.ryanhcode.sable.mixinterface.sublevel_render.vanilla.RenderSectionExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.client.shader.ShaderInstance;
import net.minecraft.client.shader.ShaderUniform;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.profiler.IProfiler;
import org.joml.*;

import java.util.Collection;

/**
 * A renderer and view area for a {@link dev.ryanhcode.sable.sublevel.SubLevel}.
 */
public class VanillaChunkedSubLevelRenderData implements SubLevelRenderData {

    private static final Matrix4f TRANSFORM = new Matrix4f();
    private static final Matrix4f MODEL_MATRIX = new Matrix4f();
    // 1.16.5: ShaderUniform.set() requires net.minecraft.util.math.vector.Matrix4f, not org.joml.Matrix4f
    private static final net.minecraft.util.math.vector.Matrix4f MC_MODEL_MATRIX = new net.minecraft.util.math.vector.Matrix4f();

    private final Vector3d origin = new Vector3d();
    /**
     * The origin(minimum) of the render section grid
     */
    private final Vector3i chunkOrigin = new Vector3i();
    /**
     * The sub-level this renderer is for
     */
    private final ClientSubLevel subLevel;
    /**
     * The size of the render section grid
     */
    private final Vector3i size = new Vector3i();
    /**
     * All render sections this renderer stores
     */
    private final ObjectList<ChunkRenderDispatcher.ChunkRender> allRenderSections = new ObjectArrayList<>();
    /**
     * All dirty render sections this renderer stores
     */
    private final ObjectList<ChunkRenderDispatcher.ChunkRender> dirtyRenderSections = new ObjectArrayList<>();
    /**
     * The grid of render sections
     */
    private ChunkRenderDispatcher.ChunkRender[] renderSections = null;
    /**
     * The section render dispatcher to build sections through
     */
    private final ChunkRenderDispatcher sectionRenderDispatcher;

    /**
     * Creates a new renderer for the given sub-level
     *
     * @param subLevel the sub-level to render
     */
    public VanillaChunkedSubLevelRenderData(final ClientSubLevel subLevel, final ChunkRenderDispatcher sectionRenderDispatcher) {
        this.subLevel = subLevel;
        this.sectionRenderDispatcher = sectionRenderDispatcher;
        this.resize();
    }

    /**
     * Gets a section in global section coordinates
     *
     * @param sections the section array
     * @param size     the dimensions of the section grid
     * @param origin   the origin of the section grid
     * @param x        the global x coordinate
     * @param y        the global y coordinate
     * @param z        the global z coordinate
     * @return the section if it exists
     */
    private static ChunkRenderDispatcher.ChunkRender getSection(final ChunkRenderDispatcher.ChunkRender[] sections, final Vector3i size, final Vector3i origin, final int x, final int y, final int z) {
        final int relX = (x - origin.x());
        final int relY = (y - origin.y());
        final int relZ = (z - origin.z());

        if (relX < 0 || relY < 0 || relZ < 0) {
            return null;
        }

        if (relX >= size.x() || relY >= size.y() || relZ >= size.z()) {
            return null;
        }

        return sections[relX + relY * size.x() + relZ * size.x() * size.y()];
    }

    /**
     * Gets an index in the render section grid from a global position
     */
    private int getIndex(final int x, final int y, final int z) {
        return (x - this.chunkOrigin.x()) + (y - this.chunkOrigin.y()) * this.size.x() + (z - this.chunkOrigin.z()) * this.size.x() * this.size.y();
    }

    /**
     * Checks if a global section coordinate is in bounds
     */
    private boolean inBounds(final int x, final int y, final int z) {
        final int localX = x - this.chunkOrigin.x();
        final int localY = y - this.chunkOrigin.y();
        final int localZ = z - this.chunkOrigin.z();
        return localX >= 0 && localY >= 0 && localZ >= 0 &&
                localX < this.size.x() && localY < this.size.y() && localZ < this.size.z();

    }

    public void resize() {
        final ChunkRenderDispatcher.ChunkRender[] oldRenderSections = this.renderSections;
        final Collection<ChunkRenderDispatcher.ChunkRender> oldRenderSectionsList = new ObjectArrayList<>(this.allRenderSections);

        this.renderSections = null;
        this.allRenderSections.clear();
        this.dirtyRenderSections.clear();

        final BoundingBox3ic bounds = this.subLevel.getPlot().getBoundingBox();

        if (bounds != null && !bounds.equals(BoundingBox3i.EMPTY) && bounds.volume() > 0.0) {
            final Vector3i minChunkPos = new Vector3i(bounds.minX() >> 4, bounds.minY() >> 4, bounds.minZ() >> 4);
            final Vector3i maxChunkPos = new Vector3i(bounds.maxX() >> 4, bounds.maxY() >> 4, bounds.maxZ() >> 4);

            final Vector3i oldSize = new Vector3i(this.size);
            final Vector3i oldOrigin = new Vector3i(this.chunkOrigin);

            this.size.set(maxChunkPos.x() - minChunkPos.x() + 1, maxChunkPos.y() - minChunkPos.y() + 1, maxChunkPos.z() - minChunkPos.z() + 1);
            this.chunkOrigin.set(minChunkPos);
            this.origin.set(minChunkPos.x() << 4, minChunkPos.y() << 4, minChunkPos.z() << 4);

            this.renderSections = new ChunkRenderDispatcher.ChunkRender[this.size.x() * this.size.y() * this.size.z()];

            for (int x = minChunkPos.x(); x <= maxChunkPos.x(); x++) {
                for (int y = minChunkPos.y(); y <= maxChunkPos.y(); y++) {
                    for (int z = minChunkPos.z(); z <= maxChunkPos.z(); z++) {
                        final ChunkRenderDispatcher.ChunkRender oldSection = getSection(oldRenderSections, oldSize, oldOrigin, x, y, z);
                        final ChunkRenderDispatcher.ChunkRender newSection;

                        if (oldRenderSections != null && oldSection != null) {
                            newSection = oldSection;
                        } else {
                            // 1.16.5: ChunkRender has no-arg constructor; use setOrigin to set position
                            newSection = this.sectionRenderDispatcher.new ChunkRender();
                            newSection.setOrigin(x << 4, y << 4, z << 4);
                            ((RenderSectionExtension) newSection).sable$addDirtyListener(this.dirtyRenderSections::add);
                        }

                        if (newSection.isDirty()) {
                            this.dirtyRenderSections.add(newSection);
                        }
                        this.renderSections[this.getIndex(x, y, z)] = newSection;
                        this.allRenderSections.add(newSection);
                    }
                }
            }

            // free old chunks
            if (oldRenderSections != null) {
                for (final ChunkRenderDispatcher.ChunkRender oldSection : oldRenderSectionsList) {
                    // if not in bounds
                    final SectionPos oldSectionPos = SectionPos.of(oldSection.getOrigin());
                    if (oldSectionPos.getX() < minChunkPos.x() || oldSectionPos.getX() > maxChunkPos.x() ||
                            oldSectionPos.getY() < minChunkPos.y() || oldSectionPos.getY() > maxChunkPos.y() ||
                            oldSectionPos.getZ() < minChunkPos.z() || oldSectionPos.getZ() > maxChunkPos.z()) {

                        oldSection.releaseBuffers();
                        // 1.16.5: updateGlobalBlockEntities and setCompiled don't exist - clear via accessor
                        ((RenderSectionAccessor) oldSection).getGlobalBlockEntities().clear();
                        // TODO: 1.16.5 has no public setCompiled - compiled chunk cleanup happens automatically
                    }
                }
            }
        }
    }

    @Override
    public void rebuild() {
        for (final ChunkRenderDispatcher.ChunkRender renderSection : this.allRenderSections) {
            renderSection.setDirty(true);
            ((RenderSectionAccessor) renderSection).getGlobalBlockEntities().clear();
        }
    }

    @Override
    public void compileSections(final Object chunkUpdates, final Object renderRegionCache, final ActiveRenderInfo camera) {
        if (this.dirtyRenderSections.isEmpty()) {
            return;
        }

        final IProfiler profiler = Minecraft.getInstance().getProfiler();
        final Vector3d cameraPos = JOMLConversion.atCenterOf(camera.getBlockPosition()).sub(8, 8, 8);
        this.subLevel.logicalPose().transformPositionInverse(cameraPos);

        // Set the plot context so World.getChunk() redirects to plot chunks during compilation
        dev.ryanhcode.sable.sublevel.render.SubLevelRenderContext.setPlot(this.subLevel.getPlot());
        try {
            final dev.ryanhcode.sable.sublevel.plot.LevelPlot plot = this.subLevel.getPlot();
            final long ctxStart = System.currentTimeMillis();
            final java.util.Collection<dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder> holders = plot.getLoadedChunks();
            int blocksInPlot = 0;
            for (dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder h : holders) {
                for (net.minecraft.world.chunk.ChunkSection sec : h.getChunk().getSections()) {
                    if (sec == null || sec.isEmpty()) continue;
                    int bl = 0;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                        if (!sec.getBlockState(x, y, z).isAir()) bl++;
                    blocksInPlot += bl;
                }
            }
            final long ctxEnd = System.currentTimeMillis();
            if (ctxEnd - lastCompileLog > 3000) {
                lastCompileLog = ctxEnd;
                Sable.LOGGER.info("[DEBUG-COMPILE-CHUNKED] subLevel plot=({}, {}), dirtySections={}, allSections={}, plotLoadedChunks={}, blocksInPlotChunks={}, origin=({},{},{})",
                        plot.plotPos.x, plot.plotPos.z,
                        this.dirtyRenderSections.size(), this.allRenderSections.size(),
                        holders.size(), blocksInPlot,
                        (int) this.origin.x, (int) this.origin.y, (int) this.origin.z);
            }

            int syncBuilt = 0;
            int asyncBuilt = 0;
            for (final ChunkRenderDispatcher.ChunkRender renderSection : this.dirtyRenderSections) {
                ((RenderSectionExtension) renderSection).sable$setListening(false);

                // 1.16.5: No PrioritizeChunkUpdates enum - use distance-based sync check
                boolean buildSync = false;
                final BlockPos origin = renderSection.getOrigin();
                buildSync = cameraPos.distanceSquared(origin.getX(), origin.getY(), origin.getZ()) < 768.0;

                if (buildSync) {
                    profiler.push("sublevel_build_near_sync");
                    // 1.16.5: rebuildChunkAsync returns void; use compileSync for synchronous build
                    renderSection.rebuildChunkAsync(this.sectionRenderDispatcher);
                    renderSection.compileSync();
                    profiler.pop();
                    syncBuilt++;
                } else {
                    profiler.push("sublevel_schedule_async_compile");
                    renderSection.rebuildChunkAsync(this.sectionRenderDispatcher);
                    profiler.pop();
                    asyncBuilt++;
                }

                // 1.16.5: setNotDirty() doesn't exist - use setDirty(false) via mixin or skip
                // The section is removed from dirtyRenderSections list below
                ((RenderSectionExtension) renderSection).sable$setListening(true);
            }
            this.dirtyRenderSections.clear();
        } finally {
            dev.ryanhcode.sable.sublevel.render.SubLevelRenderContext.clear();
        }
    }

    private static long lastCompileLog = 0;

    @Override
    public int getVisibleSectionCount() {
        return this.allRenderSections.size();
    }

    @Override
    public ClientSubLevel getSubLevel() {
        return this.subLevel;
    }

    @Override
    public boolean isSectionCompiled(final int x, final int y, final int z) {
        if (this.renderSections == null) {
            return false;
        }

        if (!this.inBounds(x, y, z)) {
            return true;
        }

        final int index = this.getIndex(x, y, z);
        return index >= 0 && index < this.renderSections.length && this.renderSections[index].getCompiledChunk() != ChunkRenderDispatcher.CompiledChunk.UNCOMPILED;
    }

    @Override
    public void setDirty(final int x, final int y, final int z, final boolean playerChanged) {
        if (this.renderSections == null) {
            return;
        }

        if (!this.inBounds(x, y, z)) {
            return;
        }

        final int index = this.getIndex(x, y, z);
        if (index >= 0 && index < this.renderSections.length) {
            this.renderSections[index].setDirty(playerChanged);
        }
    }

    /**
     * @return all render sections this renderer stores
     */
    public ObjectList<ChunkRenderDispatcher.ChunkRender> allRenderSections() {
        return this.allRenderSections;
    }

    public void renderChunkedSubLevel(final RenderType layer, final ShaderInstance shader, final Matrix4f modelView, final double camX, final double camY, final double camZ) {
        final Pose3dc renderPose = this.subLevel.renderPose();
        final Vector3d renderPos = new Vector3d(renderPose.position());
        final Quaterniondc renderRot = renderPose.orientation();
        final Vector3d renderCOR = renderRot.transform(new Vector3d(renderPose.rotationPoint()).sub(this.origin));

        float[] oldFogColor = null;

        final ShaderUniform fogColorUniform = shader.getUniform("FogColor");
        if (fogColorUniform != null) {
            // 1.16.5: WaterOcclusionContainer excluded from build - fog occlusion disabled
            // TODO: Re-enable water occlusion fog when ported to 1.16.5
        }

        final ShaderUniform sableSkyLightScale = shader.getUniform("SableSkyLightScale");
        if (sableSkyLightScale != null) {
            final int skyLight = this.subLevel.getLatestSkyLightScale();
            sableSkyLightScale.set(skyLight / 15.0f);
            sableSkyLightScale.upload();
        }

        renderPos.sub(renderCOR);

        final Matrix4f transform = TRANSFORM.identity();

        // convert the camera pos to local to the origin / rotated
        final Vector3d fogOffset = new Vector3d(camX, camY, camZ).sub(renderPos).mul(-1.0);

        transform.translate((float) (renderPos.x() - camX - fogOffset.x), (float) (renderPos.y() - camY - fogOffset.y), (float) (renderPos.z() - camZ - fogOffset.z));
        transform.rotate(new Quaternionf(renderRot));

        // 1.16.5: Always compute MC Matrix4f for shader uniform and draw call
        final Matrix4f jomlResult = modelView.mul(transform, MODEL_MATRIX);
        MC_MODEL_MATRIX.m00 = jomlResult.m00();
        MC_MODEL_MATRIX.m01 = jomlResult.m01();
        MC_MODEL_MATRIX.m02 = jomlResult.m02();
        MC_MODEL_MATRIX.m03 = jomlResult.m03();
        MC_MODEL_MATRIX.m10 = jomlResult.m10();
        MC_MODEL_MATRIX.m11 = jomlResult.m11();
        MC_MODEL_MATRIX.m12 = jomlResult.m12();
        MC_MODEL_MATRIX.m13 = jomlResult.m13();
        MC_MODEL_MATRIX.m20 = jomlResult.m20();
        MC_MODEL_MATRIX.m21 = jomlResult.m21();
        MC_MODEL_MATRIX.m22 = jomlResult.m22();
        MC_MODEL_MATRIX.m23 = jomlResult.m23();
        MC_MODEL_MATRIX.m30 = jomlResult.m30();
        MC_MODEL_MATRIX.m31 = jomlResult.m31();
        MC_MODEL_MATRIX.m32 = jomlResult.m32();
        MC_MODEL_MATRIX.m33 = jomlResult.m33();

        // 1.16.5: shader.MODEL_VIEW_MATRIX doesn't exist; use getUniform("ModelViewMat")
        final ShaderUniform modelViewMatUniform = shader.getUniform("ModelViewMat");
        if (modelViewMatUniform != null) {
            modelViewMatUniform.set(MC_MODEL_MATRIX);
            modelViewMatUniform.upload();

            // TODO: IrisCompat.isLoaded() - Iris compat not available in 1.16.5 build
            // if (IrisCompat.isLoaded()) {
            //     SableIrisCompat.refreshModelMatrices(shader);
            // }
        }

        // TODO: sorting
        // 1.16.5: shader.CHUNK_OFFSET doesn't exist; use getUniform("ChunkOffset")
        final ShaderUniform chunkOffsetUniform = shader.getUniform("ChunkOffset");

        for (final ChunkRenderDispatcher.ChunkRender renderSection : this.allRenderSections) {
            // 1.16.5: getBuffer returns null if layer not present
            final VertexBuffer buffer = renderSection.getBuffer(layer);
            if (buffer == null) {
                continue;
            }

            if (chunkOffsetUniform != null) {
                final BlockPos pos = renderSection.getOrigin();
                final Vector3d fogOffsetRot = renderRot.transformInverse(fogOffset, new Vector3d());
                chunkOffsetUniform.set((float) (pos.getX() - this.origin.x() + fogOffsetRot.x()), (float) (pos.getY() - this.origin.y() + fogOffsetRot.y()), (float) (pos.getZ() - this.origin.z() + fogOffsetRot.z()));
                chunkOffsetUniform.upload();
            }

            buffer.bind();
            // 1.16.5: VertexBuffer.draw() requires (Matrix4f, int) - MC Matrix4f and GL mode
            buffer.draw(MC_MODEL_MATRIX, 7); // 7 = GL_QUADS
        }

        if (chunkOffsetUniform != null) {
            chunkOffsetUniform.set(0f, 0f, 0f);
        }

        if (oldFogColor != null && fogColorUniform != null) {
            fogColorUniform.set(oldFogColor[0], oldFogColor[1], oldFogColor[2], oldFogColor[3]);
        }
    }

    @Override
    public void close() {
        for (final ChunkRenderDispatcher.ChunkRender section : this.allRenderSections) {
            section.releaseBuffers();
            // 1.16.5: updateGlobalBlockEntities and setCompiled don't exist - clear via accessor
            ((RenderSectionAccessor) section).getGlobalBlockEntities().clear();
            // TODO: 1.16.5 has no public setCompiled - compiled chunk cleanup happens automatically
        }
        this.allRenderSections.clear();
        this.renderSections = null;
    }

    public ChunkRenderDispatcher.ChunkRender getRenderSection(final SectionPos sectionPos) {
        if (this.renderSections == null) {
            return null;
        }

        final int index = this.getIndex(sectionPos.getX(), sectionPos.getY(), sectionPos.getZ());

        if (index < 0 || index >= this.renderSections.length) {
            return null;
        }

        return this.renderSections[index];
    }
}
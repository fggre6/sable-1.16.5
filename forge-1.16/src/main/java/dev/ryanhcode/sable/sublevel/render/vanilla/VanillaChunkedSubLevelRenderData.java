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
    private static long sable$lastDiagTime = 0;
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
        final Vector3dc renderPos = renderPose.position();
        final Quaterniondc renderRot = renderPose.orientation();
        final Vector3dc renderScale = renderPose.scale();
        final Vector3dc renderRotPoint = renderPose.rotationPoint();

        if (shader != null) {
            final ShaderUniform sableSkyLightScale = shader.getUniform("SableSkyLightScale");
            if (sableSkyLightScale != null) {
                final int skyLight = this.subLevel.getLatestSkyLightScale();
                sableSkyLightScale.set(skyLight / 15.0f);
                sableSkyLightScale.upload();
            }
        }

        // 1.16.5 fixed pipeline has no CHUNK_OFFSET / ModelViewMat shader uniforms.
        // modelView is camera-rotation-only (no -cam translation). Bake the full transform
        // into the matrix passed to VertexBuffer.draw() for each chunk:
        //   M = modelView * T(renderPos - cam) * Rot * Scale * T(chunkOrigin - rotationPoint)
        // This maps VBO local coordinates (0..16 relative to chunkOrigin, far-away plot space)
        // into player-space camera view, replacing 1.21's shader CHUNK_OFFSET compensation.
        //
        // Sodium/Oculus (present in "Optimized fps") may leave a custom shader program and VAO
        // bound at this injection point. Our draw uses the fixed-function GL matrix stack
        // (glMultMatrixf), which a bound shader program would ignore, drawing garbage over the
        // whole screen. Force program 0 + default VAO for the duration of our draw and restore.
        final int prevProgram = org.lwjgl.opengl.GL20C.glGetInteger(org.lwjgl.opengl.GL20C.GL_CURRENT_PROGRAM);
        final int prevVao = org.lwjgl.opengl.GL30C.glGetInteger(org.lwjgl.opengl.GL30C.GL_VERTEX_ARRAY_BINDING);
        final boolean diag = System.currentTimeMillis() - sable$lastDiagTime > 3000;
        if (diag) {
            sable$lastDiagTime = System.currentTimeMillis();
        }
        final int errBefore = org.lwjgl.opengl.GL11C.glGetError();
        // Bind VAO 0 so setupBufferState/clearBufferState do not corrupt Sodium's VAO,
        // but KEEP the active shader program (Oculus/Sodium's chunk shader) intact —
        // forcing glUseProgram(0) breaks Oculus's shader state and blacks the screen.
        org.lwjgl.opengl.GL30C.glBindVertexArray(0);
        if (diag) {
            Sable.LOGGER.info("[SABLE-GL] entry layer={}, prevProgram={}, prevVao={}, errBefore={}",
                    layer, prevProgram, prevVao, errBefore);
        }

        for (final ChunkRenderDispatcher.ChunkRender renderSection : this.allRenderSections) {
            final VertexBuffer buffer = renderSection.getBuffer(layer);
            if (buffer == null) {
                continue;
            }

            final BlockPos pos = renderSection.getOrigin();
            final Matrix4f chunkTransform = TRANSFORM.identity()
                    .translate((float) (renderPos.x() - camX), (float) (renderPos.y() - camY), (float) (renderPos.z() - camZ))
                    .rotate(new Quaternionf(renderRot))
                    .scale((float) renderScale.x(), (float) renderScale.y(), (float) renderScale.z())
                    .translate((float) (pos.getX() - renderRotPoint.x()), (float) (pos.getY() - renderRotPoint.y()), (float) (pos.getZ() - renderRotPoint.z()));

            final Matrix4f jomlResult = modelView.mul(chunkTransform, MODEL_MATRIX);
            // 1.16.5 关键修复：JOML Matrix4f 与 MC Matrix4f 的字段 (row,col) 约定互为转置。
            // JOML: 平移在 m30/m31/m32（列主序第 4 列），get(float[]) 按 R*4+C 输出。
            // MC:   平移在 m03/m13/m23，store(FloatBuffer) 按 C*4+R 输出。
            // 要让两者产生相同的 GL 列主序 16 float，必须 MC.mRC = joml.mCR（交换行列下标）。
            // 同名直拷会传入 Mᵀ，使 w' = tx*x+ty*y+tz*z+1 穿过 0，产生覆盖全屏的黑色退化几何。
            MC_MODEL_MATRIX.m00 = jomlResult.m00();
            MC_MODEL_MATRIX.m01 = jomlResult.m10();
            MC_MODEL_MATRIX.m02 = jomlResult.m20();
            MC_MODEL_MATRIX.m03 = jomlResult.m30();
            MC_MODEL_MATRIX.m10 = jomlResult.m01();
            MC_MODEL_MATRIX.m11 = jomlResult.m11();
            MC_MODEL_MATRIX.m12 = jomlResult.m21();
            MC_MODEL_MATRIX.m13 = jomlResult.m31();
            MC_MODEL_MATRIX.m20 = jomlResult.m02();
            MC_MODEL_MATRIX.m21 = jomlResult.m12();
            MC_MODEL_MATRIX.m22 = jomlResult.m22();
            MC_MODEL_MATRIX.m23 = jomlResult.m32();
            MC_MODEL_MATRIX.m30 = jomlResult.m03();
            MC_MODEL_MATRIX.m31 = jomlResult.m13();
            MC_MODEL_MATRIX.m32 = jomlResult.m23();
            MC_MODEL_MATRIX.m33 = jomlResult.m33();

            buffer.bind();
            // 1.16.5: vertex attribute pointers must be set against the currently bound VBO,
            // i.e. AFTER buffer.bind(), matching vanilla WorldRenderer.renderChunkLayer.
            net.minecraft.client.renderer.vertex.DefaultVertexFormats.BLOCK.setupBufferState(0L);
            final int errPreDraw = org.lwjgl.opengl.GL11C.glGetError();
            buffer.draw(MC_MODEL_MATRIX, 7); // 7 = GL_QUADS
            final int errPostDraw = org.lwjgl.opengl.GL11C.glGetError();
            net.minecraft.client.renderer.vertex.DefaultVertexFormats.BLOCK.clearBufferState();
            net.minecraft.client.renderer.vertex.VertexBuffer.unbind();
            com.mojang.blaze3d.systems.RenderSystem.clearCurrentColor();
            if (diag) {
                Sable.LOGGER.info("[SABLE-GL] chunk draw errPre={}, errPost={}, modelViewTrans=({},{},{})",
                        errPreDraw, errPostDraw,
                        String.format("%.2f", MC_MODEL_MATRIX.m03), String.format("%.2f", MC_MODEL_MATRIX.m13), String.format("%.2f", MC_MODEL_MATRIX.m23));
            }
        }

        org.lwjgl.opengl.GL30C.glBindVertexArray(prevVao);
        if (diag) {
            Sable.LOGGER.info("[SABLE-GL] exit errAfter={}, restoredVao={}",
                    org.lwjgl.opengl.GL11C.glGetError(), prevVao);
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
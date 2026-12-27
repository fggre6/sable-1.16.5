package dev.ryanhcode.sable.render.region;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.client.renderer.vertex.VertexFormat;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3i;

import java.util.Collection;

@ApiStatus.Internal
public abstract class SimpleCulledRenderRegion {
    private Collection<BlockPos> unbuiltData;
    private boolean built = false;
    private VertexBuffer buffer;
    private Vector3d origin;

    public SimpleCulledRenderRegion(final Collection<BlockPos> blocks) {
        this.unbuiltData = blocks;
    }

    public void render(final Matrix4f modelView, final Matrix4f projectionMatrix) {
        if (!this.built) {
            this.build();
        }

        // 1.16.5: RenderSystem.getShader() doesn't exist; shader managed by RenderType
        final Minecraft client = Minecraft.getInstance();
        final SubLevelAccess subLevel = Sable.HELPER.getContaining(client.level, this.origin);

        org.joml.Vector3d jomlGlobalOrigin = new org.joml.Vector3d(this.origin.x, this.origin.y, this.origin.z);
        final Quaternionf globalOrientation = new Quaternionf();

        if (subLevel instanceof ClientSubLevel) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
            final Pose3dc renderPose = clientSubLevel.renderPose();
            jomlGlobalOrigin = renderPose.transformPosition(jomlGlobalOrigin, new org.joml.Vector3d());
            globalOrientation.set(renderPose.orientation());
        }

        final Vector3d cameraPos = client.gameRenderer.getMainCamera().getPosition();
        final org.joml.Vector3d relativePos = jomlGlobalOrigin.sub(cameraPos.x, cameraPos.y, cameraPos.z, new org.joml.Vector3d());

        final Matrix4f modelViewMatrix = new Matrix4f(modelView)
                .setTranslation(0.0f, 0.0f, 0.0f)
                .translate((float) relativePos.x(), (float) relativePos.y(), (float) relativePos.z())
                .rotate(globalOrientation);

        // 1.16.5: Convert JOML Matrix4f to MC Matrix4f for VertexBuffer.draw()
        final net.minecraft.util.math.vector.Matrix4f mcMatrix = new net.minecraft.util.math.vector.Matrix4f();
        // JOML and MC Matrix4f field (row,col) conventions are transposed: MC.mRC = joml.mCR.
        mcMatrix.m00 = modelViewMatrix.m00();
        mcMatrix.m01 = modelViewMatrix.m10();
        mcMatrix.m02 = modelViewMatrix.m20();
        mcMatrix.m03 = modelViewMatrix.m30();
        mcMatrix.m10 = modelViewMatrix.m01();
        mcMatrix.m11 = modelViewMatrix.m11();
        mcMatrix.m12 = modelViewMatrix.m21();
        mcMatrix.m13 = modelViewMatrix.m31();
        mcMatrix.m20 = modelViewMatrix.m02();
        mcMatrix.m21 = modelViewMatrix.m12();
        mcMatrix.m22 = modelViewMatrix.m22();
        mcMatrix.m23 = modelViewMatrix.m32();
        mcMatrix.m30 = modelViewMatrix.m03();
        mcMatrix.m31 = modelViewMatrix.m13();
        mcMatrix.m32 = modelViewMatrix.m23();
        mcMatrix.m33 = modelViewMatrix.m33();

        this.buffer.bind();
        this.buffer.draw(mcMatrix, 7); // 7 = GL_QUADS

        VertexBuffer.unbind();
    }

    public void build() {
        final BlockPos firstBlock = this.unbuiltData.stream().findFirst().orElseThrow(() -> new RuntimeException("No blocks to build"));
        final Vector3i minBlock = new Vector3i(firstBlock.getX(), firstBlock.getY(), firstBlock.getZ());
        final Vector3i maxBlock = new Vector3i(firstBlock.getX(), firstBlock.getY(), firstBlock.getZ());
        final Vector3i currentBlock = new Vector3i();

        for (final BlockPos block : this.unbuiltData) {
            currentBlock.set(block.getX(), block.getY(), block.getZ());
            minBlock.min(currentBlock);
            maxBlock.max(currentBlock);
        }

        int gridSize = maxBlock.x() - minBlock.x() + 1;
        gridSize = Math.max(gridSize, maxBlock.y() - minBlock.y() + 1);
        gridSize = Math.max(gridSize, maxBlock.z() - minBlock.z() + 1);

        final BlockPos originBlock = new BlockPos(minBlock.x(), minBlock.y(), minBlock.z());
        this.origin = new Vector3d(originBlock.getX(), originBlock.getY(), originBlock.getZ());

        final SimpleCulledRenderRegionBuilder builder = this.createMeshBuilder(gridSize);

        for (final BlockPos blockPos : this.unbuiltData) {
            builder.add(blockPos.getX() - originBlock.getX(), blockPos.getY() - originBlock.getY(), blockPos.getZ() - originBlock.getZ());
        }

        builder.buildNoGreedy();

        // 1.16.5: Tessellator (double l) in net.minecraft.client.renderer
        final BufferBuilder bufferBuilder = Tessellator.getInstance().getBuilder();
        bufferBuilder.begin(7, this.getVertexFormat()); // 7 = GL_QUADS
        builder.render(new Matrix4f(), bufferBuilder);
        bufferBuilder.end();

        this.unbuiltData = null;
        // 1.16.5: VertexBuffer constructor requires VertexFormat
        this.buffer = new VertexBuffer(this.getVertexFormat());
        this.buffer.bind();
        this.buffer.upload(bufferBuilder);
        this.built = true;
    }

    public Vector3d getOrigin() {
        return this.origin;
    }

    public abstract SimpleCulledRenderRegionBuilder createMeshBuilder(int gridSize);

    public abstract VertexFormat getVertexFormat();

    public void free() {
        if (this.built) {
            this.buffer.close();
        }
    }
}
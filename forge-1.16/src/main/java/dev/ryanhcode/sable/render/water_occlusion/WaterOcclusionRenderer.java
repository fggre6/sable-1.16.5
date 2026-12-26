package dev.ryanhcode.sable.render.water_occlusion;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ryanhcode.sable.render.region.SimpleCulledRenderRegion;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.client.render.shader.program.ShaderProgram;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MainWindow;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.shader.ShaderInstance;
import net.minecraft.client.shader.ShaderUniform;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Set;

import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL20C.glUseProgram;
import static org.lwjgl.opengl.GL32C.GL_DEPTH_CLAMP;

/**
 * Manages water occlusion rendering for sub-levels.
 *
 * 1.16.5 notes: the GLSL preprocessor / shader injection pipeline from Veil is
 * unavailable, so {@link #isEnabled()} defaults to false. The region and
 * framebuffer management code is retained and adapted to 1.16.5 APIs so it can
 * be enabled once a shader injection path exists.
 */
@ApiStatus.Internal
public class WaterOcclusionRenderer {
    public static final WaterOcclusionRenderer INSTANCE = new WaterOcclusionRenderer();

    private final Set<SimpleCulledRenderRegion> regions = new ObjectOpenHashSet<>();
    private AdvancedFbo closeBuffer;
    private AdvancedFbo farBuffer;
    private World level;

    private static boolean isEnabled = false;

    public static boolean isEnabled() {
        return isEnabled;
    }

    public static void setIsEnabled(final boolean isEnabled) {
        WaterOcclusionRenderer.isEnabled = isEnabled;
    }

    @Nullable
    @ApiStatus.Internal
    public SimpleCulledRenderRegion addRegion(final Collection<BlockPos> blocks) {
        if (blocks.isEmpty()) {
            return null;
        }

        final SimpleCulledRenderRegion region = new WaterOcclusionRenderRegion(blocks);
        this.regions.add(region);
        return region;
    }

    public void removeRegion(final SimpleCulledRenderRegion region) {
        region.free();
        this.regions.remove(region);
    }

    private void updateFramebuffers(final boolean needed) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Framebuffer renderTarget = minecraft.getMainRenderTarget();

        if (!needed && this.closeBuffer != null) {
            this.closeBuffer.free();
            this.farBuffer.free();
            this.closeBuffer = null;
            this.farBuffer = null;
        }

        if (needed && (this.closeBuffer == null || renderTarget.width != this.closeBuffer.getWidth()
                || renderTarget.height != this.farBuffer.getHeight())) {
            if (this.closeBuffer != null) {
                this.closeBuffer.free();
                this.farBuffer.free();
            }

            this.closeBuffer = AdvancedFbo.withSize(renderTarget.width, renderTarget.height)
                    .addColorTextureBuffer().setDepthTextureBuffer().build(true);
            this.farBuffer = AdvancedFbo.withSize(renderTarget.width, renderTarget.height)
                    .addColorTextureBuffer().setDepthTextureBuffer().build(true);
        }
    }

    public void preRenderTranslucent(final Matrix4f modelView, final Matrix4f projMat) {
        if (!isEnabled()) {
            return;
        }

        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(this.level);
        final boolean needed = !this.regions.isEmpty() && container != null;

        this.updateFramebuffers(needed);

        if (!needed) {
            return;
        }

        final Vector3d cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        final org.joml.Matrix4f jomlModelView = toJoml(modelView);

        this.closeBuffer.bind(true);

        // if we're inside any of the regions, we need to clear the depth to 0
        final boolean cameraOccluded = container.isOccluded(cameraPos);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        // 1.16.5: no RenderSystem.setShader(); use the fixed-function pipeline
        glUseProgram(0);

        glEnable(GL_DEPTH_CLAMP);
        this.closeBuffer.clear(0.0F, 0.0F, 0.0F, 0.0F, cameraOccluded ? 0.0F : 1.0F, this.closeBuffer.getClearMask());
        glCullFace(GL_BACK);

        for (final SimpleCulledRenderRegion region : this.regions) {
            region.render(jomlModelView, null);
        }
        AdvancedFbo.unbind();

        this.farBuffer.bind(true);
        this.farBuffer.clear();
        glCullFace(GL_FRONT);

        for (final SimpleCulledRenderRegion region : this.regions) {
            region.render(jomlModelView, null);
        }
        AdvancedFbo.unbind();

        // reset state
        glCullFace(GL_BACK);
        glDisable(GL_DEPTH_CLAMP);
        ShaderProgram.unbind();
    }

    public void setupTranslucentShader(final ShaderInstance shader) {
        if (!isEnabled() || shader == null) {
            return;
        }

        // 1.16.5: net.minecraft.client.shader.ShaderInstance provides getUniform / setSampler
        final ShaderUniform uniform = shader.getUniform(SableWaterOcclusionPreProcessor.ENABLE_UNIFORM);

        if (this.closeBuffer == null) {
            if (uniform != null) {
                uniform.set(0.0F);
            }
            return;
        }

        final MainWindow window = Minecraft.getInstance().getWindow();
        final ShaderUniform screenSize = shader.getUniform(SableWaterOcclusionPreProcessor.SCREEN_SIZE_UNIFORM);
        if (screenSize != null) {
            screenSize.set((float) window.getWidth(), (float) window.getHeight());
        }
        if (uniform != null) {
            uniform.set(1.0F);
        }

        shader.setSampler(SableWaterOcclusionPreProcessor.CLOSE_SAMPLER_NAME,
                () -> this.closeBuffer.getDepthTextureAttachment());
        shader.setSampler(SableWaterOcclusionPreProcessor.FAR_SAMPLER_NAME,
                () -> this.farBuffer.getDepthTextureAttachment());
    }

    public void update() {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.level != this.level) {
            this.level = minecraft.level;

            this.regions.forEach(SimpleCulledRenderRegion::free);
            this.regions.clear();
        }
    }

    private static org.joml.Matrix4f toJoml(final Matrix4f mc) {
        final org.joml.Matrix4f result = new org.joml.Matrix4f();
        result.m00(mc.m00); result.m01(mc.m01); result.m02(mc.m02); result.m03(mc.m03);
        result.m10(mc.m10); result.m11(mc.m11); result.m12(mc.m12); result.m13(mc.m13);
        result.m20(mc.m20); result.m21(mc.m21); result.m22(mc.m22); result.m23(mc.m23);
        result.m30(mc.m30); result.m31(mc.m31); result.m32(mc.m32); result.m33(mc.m33);
        return result;
    }
}

package dev.ryanhcode.sable.mixin.sublevel_render;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.math.vector.Vector3d;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.concurrent.atomic.AtomicInteger;

@Mixin(WorldRenderer.class)
public class LevelRendererMixin {

    @Shadow(aliases = {"field_72769_h"})
    @Nullable
    private ClientWorld level;

    private static long sable$lastRenderLogTime = 0;

    @Inject(method = "allChanged", at = @At("TAIL"))
    private void sable$allChanged(final CallbackInfo ci) {
        if (this.level == null) {
            return;
        }

        final Iterable<ClientSubLevel> sublevels = ((ClientSubLevelContainer) ((SubLevelContainerHolder) this.level).sable$getPlotContainer()).getAllSubLevels();
        for (final ClientSubLevel sublevel : sublevels) {
            if (sublevel.getRenderData() != null) {
                sublevel.getRenderData().rebuild();
            }
        }
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/DimensionRenderInfo;constantAmbientLight()Z", ordinal = 0, shift = At.Shift.BEFORE))
    private void sable$renderSingleBlockSubLevels(final MatrixStack poseStack, final float partialTicks, final long finishNanoTime, final boolean drawBlockOutline, final ActiveRenderInfo camera, final GameRenderer gameRenderer, final LightTexture lightTexture, final net.minecraft.util.math.vector.Matrix4f projection, final CallbackInfo ci) {
        final Iterable<ClientSubLevel> sublevels = ((ClientSubLevelContainer) ((SubLevelContainerHolder) this.level).sable$getPlotContainer()).getAllSubLevels();
        final Vector3d cameraPosition = camera.getPosition();

        // Throttle to max 1 log per 3 sec to avoid spam
        final long now = System.currentTimeMillis();
        if (now - sable$lastRenderLogTime > 3000) {
            sable$lastRenderLogTime = now;
            final AtomicInteger count = new AtomicInteger();
            final AtomicInteger nullRD = new AtomicInteger();
            final AtomicInteger chunkedRD = new AtomicInteger();
            final AtomicInteger singleRD = new AtomicInteger();
            final StringBuilder perSub = new StringBuilder();
            for (final ClientSubLevel sublevel : sublevels) {
                count.incrementAndGet();
                final SubLevelRenderData rd = sublevel.getRenderData();
                if (rd == null) {
                    nullRD.incrementAndGet();
                } else if (rd instanceof dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData) {
                    chunkedRD.incrementAndGet();
                } else if (rd instanceof dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData) {
                    singleRD.incrementAndGet();
                }
                final dev.ryanhcode.sable.companion.math.Pose3dc pose = sublevel.renderPose(partialTicks);
                final dev.ryanhcode.sable.companion.math.BoundingBox3ic pb = sublevel.getPlot().getBoundingBox();
                perSub.append(String.format("\n  [#%d] plot=(%d,%d) final=%b pose=[%.2f,%.2f,%.2f] rotPt=[%.2f,%.2f,%.2f] bounds=[(%d,%d,%d)->(%d,%d,%d)] rd=%s",
                        count.get(),
                        sublevel.getPlot().plotPos.x, sublevel.getPlot().plotPos.z,
                        sublevel.isFinalized(),
                        pose.position().x(), pose.position().y(), pose.position().z(),
                        pose.rotationPoint().x(), pose.rotationPoint().y(), pose.rotationPoint().z(),
                        pb.minX(), pb.minY(), pb.minZ(), pb.maxX(), pb.maxY(), pb.maxZ(),
                        rd == null ? "NULL" : rd.getClass().getSimpleName()));
            }
            Sable.LOGGER.info("[DEBUG-RENDER] Frame: totalSubLevels={}, nullRD={}, chunkedRD={}, singleRD={}, camera=[{},{},{}]{}",
                    count.get(), nullRD.get(), chunkedRD.get(), singleRD.get(),
                    String.format("%.2f", cameraPosition.x), String.format("%.2f", cameraPosition.y), String.format("%.2f", cameraPosition.z),
                    perSub.toString());
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("RENDER",
                    "Frame: totalSubLevels=%d, nullRD=%d, chunkedRD=%d, singleRD=%d, camera=(%.2f,%.2f,%.2f)%s",
                    count.get(), nullRD.get(), chunkedRD.get(), singleRD.get(),
                    cameraPosition.x, cameraPosition.y, cameraPosition.z, perSub.toString());
        }

        final FloatBuffer buffer = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        poseStack.last().pose().store(buffer);
        buffer.flip();
        final Matrix4f modelView = new Matrix4f(buffer);
        buffer.clear();
        projection.store(buffer);
        buffer.flip();
        final Matrix4f projectionJoml = new Matrix4f(buffer);
        SubLevelRenderDispatcher.get().renderAfterSections(sublevels, cameraPosition.x, cameraPosition.y, cameraPosition.z, modelView, projectionJoml, partialTicks);
    }

}
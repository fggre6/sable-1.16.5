package dev.ryanhcode.sable.mixin.sublevel_render.impl.vanilla;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.profiler.IProfiler;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, priority = 1002)
public abstract class LevelRendererMixin {

    @Shadow(aliases = {"field_72769_h"})
    private @Nullable ClientWorld level;

    @Shadow(aliases = {"field_72777_q"})
    @Final
    private Minecraft minecraft;

    @Inject(method = "compileChunksUntil", at = @At("TAIL"))
    private void sable$compileSections(final long maxTime, final CallbackInfo ci) {
        final Iterable<ClientSubLevel> sublevels = ((ClientSubLevelContainer) ((SubLevelContainerHolder) this.level).sable$getPlotContainer()).getAllSubLevels();
        final ActiveRenderInfo camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        for (final ClientSubLevel sublevel : sublevels) {
            if (sublevel.getRenderData() != null) {
                sublevel.getRenderData().compileSections(null, null, camera);
            }
        }
    }

    @Inject(method = "setupRender", at = @At("HEAD"))
    public void sable$cull(final ActiveRenderInfo camera, final ClippingHelper frustum, final boolean hasCapturedFrustum, final int renderDistance, final boolean isSpectator, final CallbackInfo ci) {
        if (hasCapturedFrustum) {
            return;
        }

        final SubLevelRenderDispatcher dispatcher = SubLevelRenderDispatcher.get();
        dispatcher.preRenderChunks(camera);

        final IProfiler profiler = this.minecraft.getProfiler();
        profiler.push("sub_level_section_occlusion_graph");

        final Iterable<ClientSubLevel> sublevels = ((ClientSubLevelContainer) ((SubLevelContainerHolder) this.level).sable$getPlotContainer()).getAllSubLevels();
        final Vector3d cameraPosition = camera.getPosition();
        dispatcher.updateCulling(sublevels, cameraPosition.x, cameraPosition.y, cameraPosition.z, frustum, isSpectator);

        profiler.pop();
    }

    // 1.16.5: renderChunkLayer is private and refmap remapping is unreliable.
    // All sub-level rendering is handled from renderLevel injection in
    // sublevel_render.LevelRendererMixin which calls renderAfterSections.
    // renderAfterSections iterates all chunk layers internally.
}

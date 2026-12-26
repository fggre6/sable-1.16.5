package foundry.veil.api.event;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderTypeBuffers;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Quaternion;

import java.util.ArrayList;
import java.util.List;

/**
 * Veil shim - Render level stage event for 1.16.5.
 * Maps to Forge's RenderWorldLastEvent and similar render events.
 */
public class VeilRenderLevelStageEvent {

    private static final List<StageCallback> CALLBACKS = new ArrayList<>();

    public enum Stage {
        AFTER_SKY,
        AFTER_SOLID_BLOCKS,
        AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS,
        AFTER_CUTOUT_BLOCKS,
        AFTER_ENTITIES,
        AFTER_BLOCK_ENTITIES,
        AFTER_TRANSLUCENT_BLOCKS,
        AFTER_TRIPWIRE_BLOCKS,
        AFTER_PARTICLES,
        AFTER_WEATHER,
        AFTER_LEVEL
    }

    /**
     * Functional interface for render level stage callbacks.
     * On 1.16.5, some parameters are adapted.
     */
    @FunctionalInterface
    public interface StageCallback {
        void render(Stage stage, WorldRenderer levelRenderer,
                    IRenderTypeBuffer.Impl bufferSource,
                    MatrixStack matrixStack,
                    Matrix4f modelViewMat, Matrix4f projMat,
                    int renderTicks, float partialTick,
                    net.minecraft.client.renderer.ActiveRenderInfo camera,
                    ClippingHelper frustum);
    }

    public static void registerCallback(StageCallback callback) {
        CALLBACKS.add(callback);
    }

    public static void fire(Stage stage, WorldRenderer levelRenderer,
                            IRenderTypeBuffer.Impl bufferSource,
                            MatrixStack matrixStack,
                            Matrix4f modelViewMat, Matrix4f projMat,
                            int renderTicks, float partialTick,
                            net.minecraft.client.renderer.ActiveRenderInfo camera,
                            ClippingHelper frustum) {
        for (StageCallback callback : CALLBACKS) {
            callback.render(stage, levelRenderer, bufferSource, matrixStack,
                    modelViewMat, projMat, renderTicks, partialTick, camera, frustum);
        }
    }
}
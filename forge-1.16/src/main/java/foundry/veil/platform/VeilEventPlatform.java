package foundry.veil.platform;

import foundry.veil.api.client.editor.EditorManager;
import foundry.veil.api.client.render.shader.processor.ShaderPreProcessor;
import foundry.veil.api.event.VeilRenderLevelStageEvent;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Veil shim - Event platform for registering Veil callbacks.
 * On 1.16.5 Forge, these are no-ops or delegate to Forge event bus.
 */
public enum VeilEventPlatform {
    INSTANCE;

    private EditorManager editorManager = null;

    /**
     * Called when the Veil renderer becomes available.
     * On 1.16.5, Veil doesn't exist so this is a no-op stub.
     */
    public <R> void onVeilRendererAvailable(Consumer<R> rendererConsumer) {
        // No-op: Veil renderer not available on 1.16.5
    }

    /**
     * Register a shader preprocessor.
     * On 1.16.5, shader preprocessing is not available.
     */
    public <P, R> void onVeilAddShaderProcessors(BiConsumer<P, R> handler) {
        // No-op: Veil shader processors not available on 1.16.5
    }

    /**
     * Register a render level stage callback.
     * The callback receives (Stage, LevelRenderer, BufferSource, MatrixStack, Matrix4fc, Matrix4fc, int, DeltaTracker, Camera, Frustum)
     */
    public void onVeilRenderLevelStage(VeilRenderLevelStageEvent.StageCallback callback) {
        // Register on Forge render events instead - stored for later use
        VeilRenderLevelStageEvent.registerCallback(callback);
    }

    public void setEditorManager(EditorManager manager) {
        this.editorManager = manager;
    }

    public EditorManager getEditorManager() {
        return editorManager;
    }
}
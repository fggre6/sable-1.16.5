package foundry.veil.api.client.render.rendertype;

import net.minecraft.client.renderer.RenderType;

import java.util.List;

/**
 * Veil shim - Render type wrappers for 1.16.5.
 */
public class VeilRenderType {

    /**
     * Wrapper around a RenderType that can be unwrapped.
     */
    public static class RenderTypeWrapper extends RenderType {
        private final RenderType wrapped;

        public RenderTypeWrapper(RenderType wrapped) {
            // 1.16.5: RenderType has no setupState()/clearState() methods; pass no-op runnables.
            // Callers should use get() to access the wrapped type for actual rendering.
            super(wrapped.toString(), wrapped.format(), wrapped.mode(),
                  wrapped.bufferSize(), wrapped.affectsCrumbling(), false, () -> {}, () -> {});
            this.wrapped = wrapped;
        }

        public RenderType get() {
            return wrapped;
        }
    }

    /**
     * A render type with multiple layers.
     */
    public static class LayeredRenderType extends RenderType {
        private final List<RenderType> layers;

        public LayeredRenderType(List<RenderType> layers) {
            // 1.16.5: VertexFormat.Mode doesn't exist; draw mode is an int (7 = GL_QUADS)
            super("layered", layers.isEmpty() ? net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION : layers.get(0).format(),
                  layers.isEmpty() ? 7 : layers.get(0).mode(),
                  0, false, false, () -> {}, () -> {});
            this.layers = layers;
        }

        public List<RenderType> getLayers() {
            return layers;
        }
    }
}
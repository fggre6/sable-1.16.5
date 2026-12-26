package foundry.veil.api.client.render.profiler;

/**
 * Veil shim - Render profiler for 1.16.5.
 */
public class VeilRenderProfiler {

    private static final VeilRenderProfiler INSTANCE = new VeilRenderProfiler();

    public static VeilRenderProfiler get() {
        return INSTANCE;
    }

    public void push(String name, RenderProfilerCounter counter) {
        // No-op
    }

    public void pop() {
        // No-op
    }
}
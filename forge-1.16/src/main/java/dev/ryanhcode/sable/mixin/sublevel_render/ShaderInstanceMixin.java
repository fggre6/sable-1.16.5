package dev.ryanhcode.sable.mixin.sublevel_render;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.render.SableShaderStorage;
import net.minecraft.client.shader.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Tracks the currently applied shader, since 1.16.5 lacks RenderSystem.getShader().
 */
@Mixin(ShaderInstance.class)
public class ShaderInstanceMixin {

    private static final AtomicInteger applyCount = new AtomicInteger();
    private static final AtomicLong lastLog = new AtomicLong(0);

    @Inject(method = "apply()V", at = @At("HEAD"))
    private void sable$trackShader(CallbackInfo ci) {
        final ShaderInstance shader = (ShaderInstance) (Object) this;
        SableShaderStorage.setCurrentShader(shader);
        final int c = applyCount.incrementAndGet();
        final long now = System.currentTimeMillis();
        if (now - lastLog.get() > 3000) {
            lastLog.set(now);
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("SHADER",
                    "applyCount=%d, currentShader=%s", c,
                    shader == null ? "null" : shader.toString());
        }
    }
}


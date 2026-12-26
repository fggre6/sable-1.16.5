package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.render_fixes;

import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SafeBlockEntityRenderer.class)
public class SafeBlockEntityRendererMixin {

    @ModifyVariable(method = "shouldCullItem", at = @At("HEAD"), remap = false, argsOnly = true)
    public Vector3d sable$projectItemPos(final Vector3d itemPos) {
        return Sable.HELPER.projectOutOfSubLevel(Minecraft.getInstance().level, itemPos);
    }
}
package dev.ryanhcode.sable.mixin.block_decal_render;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.Quaternion;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Changes the distance block damage is rendered from, and transforms block damage rendering for sublevels.
 */
@Mixin(WorldRenderer.class)
public abstract class LevelRendererMixin {

    // Storage vectors to avoid repeated allocation
    private final @Unique Quaternion sable$orientationStorage = new Quaternion(0, 0, 0, 1);

    @Shadow
    @Nullable
    private ClientWorld level;

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/matrix/MatrixStack;last()Lcom/mojang/blaze3d/matrix/MatrixStack$Entry;", shift = At.Shift.BEFORE))
    private void sable$preRenderBlockDamage(final float partialTicks, final boolean bl, final ActiveRenderInfo camera, final GameRenderer gameRenderer, final LightTexture lightTexture, final Matrix4f matrix4f, final Matrix4f matrix4f2, final CallbackInfo ci, @Local(ordinal = 0) final MatrixStack ps, @Local(ordinal = 0) final BlockPos pos) {

        final Vector3d plotPos = new Vector3d(pos.getX(), pos.getY(), pos.getZ());
        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(this.level, plotPos);

        if (subLevel == null) {
            return;
        }

        final Pose3dc renderPose = subLevel.renderPose();
        final Vector3d cameraPos = camera.getPosition();
        final Vector3d projectedPos = renderPose.transformPosition(plotPos);

        ps.pop();
        ps.push();

        ps.translate(projectedPos.x - cameraPos.x, projectedPos.y - cameraPos.y, projectedPos.z - cameraPos.z);
        final Quaterniondc orientation = renderPose.orientation();
        this.sable$orientationStorage.set((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w());
        ps.rotate(this.sable$orientationStorage);
    }

    @ModifyConstant(method = "render", constant = @Constant(doubleValue = 1024.0, ordinal = 0))
    private double sable$blockDamageDistance(final double originalBlockDamageDistanceConstant) {
        return Double.MAX_VALUE;
    }
}
package dev.ryanhcode.sable.mixin.block_decal_render;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.DestroyBlockProgress;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.SortedSet;

/**
 * Changes the distance block damage is rendered from, and transforms block damage rendering for sublevels.
 */
@Mixin(WorldRenderer.class)
public abstract class LevelRendererMixin {

    // Storage quaternion to avoid repeated allocation
    private final @Unique Quaternion sable$orientationStorage = new Quaternion(0.0F, 0.0F, 0.0F, 1.0F);

    @Shadow(aliases = {"field_72769_h"})
    @Nullable
    private ClientWorld level;

    // 1.16.5: method is renderLevel(MatrixStack, float, long, boolean, ActiveRenderInfo, GameRenderer, LightTexture, Matrix4f).
    // ordinal = 4 targets MatrixStack#last() inside the block-destruction rendering section (after the 1024.0 distance check).
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/matrix/MatrixStack;last()Lcom/mojang/blaze3d/matrix/MatrixStack$Entry;", shift = At.Shift.BEFORE, ordinal = 4))
    private void sable$preRenderBlockDamage(final MatrixStack ps, final float partialTicks, final long gameTime, final boolean bl,
                                            final ActiveRenderInfo camera, final GameRenderer gameRenderer,
                                            final LightTexture lightTexture, final Matrix4f projectionMatrix,
                                            final CallbackInfo ci, @Local(ordinal = 0) final SortedSet progressSet) {
        if (progressSet == null || progressSet.isEmpty()) {
            return;
        }
        final DestroyBlockProgress progress = (DestroyBlockProgress) progressSet.last();
        final Vector3d plotPos = new Vector3d(
                progress.getPos().getX(), progress.getPos().getY(), progress.getPos().getZ());

        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(this.level, plotPos);
        if (!(subLevelAccess instanceof ClientSubLevel)) {
            return;
        }

        final ClientSubLevel subLevel = (ClientSubLevel) subLevelAccess;
        final Pose3dc renderPose = subLevel.renderPose();
        final Vector3d cameraPos = camera.getPosition();
        final Vector3d projectedPos = JOMLConversion.toMojang(renderPose.transformPosition(JOMLConversion.toJOML(plotPos)));

        ps.popPose();
        ps.pushPose();

        ps.translate(projectedPos.x - cameraPos.x, projectedPos.y - cameraPos.y, projectedPos.z - cameraPos.z);
        final Quaterniondc orientation = renderPose.orientation();
        this.sable$orientationStorage.set((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w());
        ps.mulPose(this.sable$orientationStorage);
    }

    @ModifyConstant(method = "renderLevel", constant = @Constant(doubleValue = 1024.0, ordinal = 0))
    private double sable$blockDamageDistance(final double originalBlockDamageDistanceConstant) {
        return Double.MAX_VALUE;
    }
}

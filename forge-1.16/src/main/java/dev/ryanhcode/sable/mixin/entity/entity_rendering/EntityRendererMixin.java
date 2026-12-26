package dev.ryanhcode.sable.mixin.entity.entity_rendering;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Shadow
    @Final
    protected EntityRendererManager entityRenderDispatcher;

    @ModifyReturnValue(method = "getPackedLightCoords", at = @At("RETURN"))
    public final int sable$getPackedLightCoords(final int original, final Entity arg, final float f) {
        final org.joml.Vector3d lightProbeOffset = JOMLConversion.toJOML(arg.getLightProbePosition(f).subtract(arg.getEyePosition(f)));
        final org.joml.Vector3d lightProbePosition = Sable.HELPER.getEyePositionInterpolated(arg, f)
                .add(lightProbeOffset.x, lightProbeOffset.y, lightProbeOffset.z);
        final BlockPos blockpos = new BlockPos(lightProbePosition.x, lightProbePosition.y, lightProbePosition.z);
        return LightTexture.pack(
                sable$getSubLevelAccountedBlockLight(original, arg.level, LightType.BLOCK, blockpos, lightProbePosition),
                sable$getSubLevelAccountedSkyLight(original, arg.level, LightType.SKY, blockpos, lightProbePosition));
    }

    @Redirect(method = "getSkyLightLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBrightness(Lnet/minecraft/world/LightType;Lnet/minecraft/util/math/BlockPos;)I"))
    private int sable$getSkyLightLevel(final World instance, final LightType lightLayer, final BlockPos blockPos) {
        return sable$getSubLevelAccountedSkyLight(-1, instance, lightLayer, blockPos, JOMLConversion.atCenterOf(blockPos));
    }

    @Unique
    private static int sable$getSubLevelAccountedSkyLight(final int original, final World instance, final LightType lightLayer, final BlockPos blockPos, final Vector3dc probePosition) {
        final Iterable<SubLevel> all = Sable.HELPER.getAllIntersecting(instance, new BoundingBox3d(blockPos));

        int baseBrightness = original == -1 ? instance.getBrightness(lightLayer, blockPos) : LightTexture.sky(original);
        final BlockPos.MutableBlockPos localPosition = new BlockPos.MutableBlockPos();
        final BlockPos.MutableBlockPos heightmapPos = new BlockPos.MutableBlockPos();
        final org.joml.Vector3d tempProbePosition = new org.joml.Vector3d();

        for (final SubLevel subLevel : all) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;

            clientSubLevel.renderPose().transformPositionInverse(probePosition, tempProbePosition);
            localPosition.set(tempProbePosition.x, tempProbePosition.y, tempProbePosition.z);

            final World level = subLevel.getLevel();
            heightmapPos.setWithOffset(localPosition, Direction.UP);
            final LevelPlot plot = subLevel.getPlot();
            boolean isAboveGround = false;

            while (heightmapPos.getY() >= plot.getBoundingBox().minY()) {
                if (!level.getBlockState(heightmapPos).isAir()) {
                    isAboveGround = true;
                    break;
                }

                heightmapPos.move(Direction.DOWN);
            }

            if (isAboveGround) {
                if (lightLayer == LightType.BLOCK) {
                    baseBrightness = Math.max(baseBrightness, level.getBrightness(lightLayer, localPosition));
                } else if (lightLayer == LightType.SKY) {
                    final int brightness = clientSubLevel.scaleSkyLight(level.getBrightness(lightLayer, localPosition));
                    baseBrightness = Math.min(baseBrightness, brightness);
                }
            }
        }

        return baseBrightness;
    }

    @Redirect(method = "getBlockLightLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBrightness(Lnet/minecraft/world/LightType;Lnet/minecraft/util/math/BlockPos;)I"))
    private int sable$getBlockLightLevel(final World instance, final LightType lightLayer, final BlockPos blockPos) {
        return sable$getSubLevelAccountedBlockLight(-1, instance, lightLayer, blockPos, JOMLConversion.atCenterOf(blockPos));
    }

    @Unique
    private static int sable$getSubLevelAccountedBlockLight(final int original, final World instance, final LightType lightLayer, final BlockPos blockPos, final Vector3dc lightProbePosition) {
        final Iterable<SubLevel> all = Sable.HELPER.getAllIntersecting(instance, new BoundingBox3d(blockPos).expand(2.0));

        int l = original == -1 ? instance.getBrightness(lightLayer, blockPos) : LightTexture.block(original);
        final BlockPos.MutableBlockPos probeBlockPos = new BlockPos.MutableBlockPos();
        final org.joml.Vector3d tempProbePosition = new org.joml.Vector3d();

        for (final SubLevel subLevel : all) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
            clientSubLevel.renderPose().transformPositionInverse(lightProbePosition, tempProbePosition);
            l = Math.max(l, subLevel.getLevel().getBrightness(lightLayer, probeBlockPos.set(tempProbePosition.x, tempProbePosition.y, tempProbePosition.z)));
        }
        return l;
    }

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void sable$shouldRender(final Entity entity, final ClippingHelper frustum, final double pCamX, final double pCamY, final double pCamZ, final CallbackInfoReturnable<Boolean> cir) {
        if (entity.noCulling) {
            cir.setReturnValue(true);
            return;
        }

        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(entity);

        if (subLevel != null) {
            final org.joml.Vector3d globalPos = subLevel.renderPose().transformPosition(JOMLConversion.toJOML(entity.position()));
            final AxisAlignedBB aabb = new AxisAlignedBB(globalPos.x - 2.0D, globalPos.y - 2.0D, globalPos.z - 2.0D, globalPos.x + 2.0D, globalPos.y + 2.0D, globalPos.z + 2.0D);

            cir.setReturnValue(frustum.isVisible(aabb));
            return;
        }

        // on fast moving sub-levels
        final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(entity);

        if (trackingSubLevel != null) {
            final float pt = MathHelper.clamp(Minecraft.getInstance().getDeltaFrameTime(), 0.0F, 1.0F);
            final org.joml.Vector3d positionInterpolated = Sable.HELPER.getEyePositionInterpolated(entity, pt)
                    .subtract(0.0, entity.getEyeHeight(), 0.0);

            AxisAlignedBB aABB = entity.getBoundingBoxForCulling().inflate(0.5);
            if (aABB.hasNaN() || aABB.getSize() == 0.0) {
                aABB = new AxisAlignedBB(entity.getX() - 2.0, entity.getY() - 2.0, entity.getZ() - 2.0, entity.getX() + 2.0, entity.getY() + 2.0, entity.getZ() + 2.0);
            }

            final Vector3d offset = JOMLConversion.toMojang(positionInterpolated.subtract(entity.getX(), entity.getY(), entity.getZ()));
            aABB = aABB.move(offset);

            cir.setReturnValue(frustum.isVisible(aABB));
        }
    }
}

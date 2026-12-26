package dev.ryanhcode.sable.neoforge.mixin.block_entity_visible;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.tileentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = LevelRenderer.class, priority = 2000)
public class LevelRendererMixin {

    /**
     * @author RyanH
     * @reason Take sub-levels into account for visibility check
     */
    @SuppressWarnings("unchecked")
    @Redirect(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;isBlockEntityRendererVisible(Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;Lnet/minecraft/world/level/block/entity/TileEntity;Lnet/minecraft/client/renderer/culling/Frustum;)Z"), require = 0)
    private static <T extends TileEntity> boolean isBlockEntityRendererVisible(final BlockEntityRenderDispatcher dispatcher, final TileEntity blockEntity, final Frustum frustum) {
        final BlockEntityRenderer<T> renderer = (BlockEntityRenderer<T>) dispatcher.getRenderer(blockEntity);

        if (renderer == null) return false;

        AxisAlignedBB renderBounds = renderer.getRenderBoundingBox((T) blockEntity);

        final SubLevel subLevel = Sable.HELPER.getContainingClient(renderBounds.getCenter());

        if (subLevel != null) {
            final BoundingBox3d bb = new BoundingBox3d(renderBounds);
            renderBounds = bb.transform(subLevel.logicalPose(), bb).toMojang();
        }

        return frustum.isVisible(renderBounds);
    }
}
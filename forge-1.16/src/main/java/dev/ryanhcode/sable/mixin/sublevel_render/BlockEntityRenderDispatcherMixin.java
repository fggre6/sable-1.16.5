package dev.ryanhcode.sable.mixin.sublevel_render;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TileEntityRendererDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin implements BlockEntityRenderDispatcherExtension {

    @Unique
    private Vector3d sable$cameraPos;

    @Redirect(method = "setupAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WorldRenderer;getLightColor(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/util/math/BlockPos;)I"), require = 0)
    private static int sable$getLightColor(final IBlockDisplayReader blockAndTintGetter, final BlockPos blockPos) {
        final ClientSubLevelAccess subLevel = Sable.HELPER.getContainingClient(blockPos);

        final int existingColor = WorldRenderer.getLightColor(blockAndTintGetter, blockPos);
        return subLevel instanceof ClientSubLevel ? ((ClientSubLevel) subLevel).scaleLightColor(existingColor) : existingColor;
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ActiveRenderInfo;getPosition()Lnet/minecraft/util/math/vector/Vector3d;"), require = 0)
    public Vector3d sable$moveCameraPosForCheck(final ActiveRenderInfo activeRenderInfo) {
        return this.sable$cameraPos != null ? this.sable$cameraPos : activeRenderInfo.getPosition();
    }

    @Override
    public void sable$setCameraPosition(@Nullable final Vector3d pos) {
        this.sable$cameraPos = pos;
    }
}
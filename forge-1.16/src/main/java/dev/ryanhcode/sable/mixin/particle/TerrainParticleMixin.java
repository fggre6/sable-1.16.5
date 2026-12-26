package dev.ryanhcode.sable.mixin.particle;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.DiggingParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DiggingParticle.class)
public abstract class TerrainParticleMixin extends Particle {

    @Shadow(aliases = {"field_181019_az"})
    private BlockPos pos;

    protected TerrainParticleMixin(final ClientWorld clientLevel, final double d, final double e, final double f) {
        super(clientLevel, d, e, f);
    }

    @Redirect(method = "getLightColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WorldRenderer;getLightColor(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/util/math/BlockPos;)I"))
    private int sable$getLightColor(final IBlockDisplayReader blockAndTintGetter, final BlockPos blockPos,
                                    @Local(ordinal = 0) final int existingColor) {
        final ClientSubLevelContainer container = (ClientSubLevelContainer) SubLevelContainer.getContainer(Minecraft.getInstance().level);
        final ClientSubLevelAccess access = Sable.HELPER.getContainingClient(this.pos);

        if (access instanceof ClientSubLevel) {
            final int color = WorldRenderer.getLightColor(blockAndTintGetter, blockPos);
            return ((ClientSubLevel) access).scaleLightColor(color);
        } else if (container != null && container.inBounds(blockPos.getX() >> 4, blockPos.getZ() >> 4)) {
            return existingColor;
        }

        return WorldRenderer.getLightColor(blockAndTintGetter, blockPos);
    }

}

package dev.ryanhcode.sable.mixin.plot.lighting;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.world.chunk.AbstractChunkProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.lighting.WorldLightManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Chunk.class)
public class LevelChunkMixin {

    @Shadow(remap = false) @Final private World field_76637_e; // level

    /**
     * Return the plot light engine if we're in a plot
     */
    @Redirect(method ="setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/AbstractChunkProvider;getLightEngine()Lnet/minecraft/world/lighting/WorldLightManager;"))
    public WorldLightManager sable$getLightEngine(final AbstractChunkProvider instance) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.field_76637_e);

        if (container != null && this.field_76637_e instanceof ServerWorld) {
            final Chunk chunk = (Chunk) (Object) this;
            final LevelPlot plot = container.getPlot(chunk.getPos());

            if (plot != null) {
                return plot.getLightEngine();
            }
        }

        return instance.getLightEngine();
    }

}
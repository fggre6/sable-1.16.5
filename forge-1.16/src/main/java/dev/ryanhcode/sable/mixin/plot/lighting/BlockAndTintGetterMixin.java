package dev.ryanhcode.sable.mixin.plot.lighting;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.LightType;
import net.minecraft.world.lighting.WorldLightManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(IBlockDisplayReader.class)
public interface BlockAndTintGetterMixin {

    @Shadow WorldLightManager getLightEngine();

    /**
     * @author RyanH
     * @reason Make brightness queries in plots use the plot light engine
     */
    @Overwrite(aliases = {"func_226658_a_"})
    default int getBrightness(final LightType lightLayer, final BlockPos blockPos) {
        WorldLightManager engine = this.getLightEngine();

        if (this instanceof SubLevelContainerHolder) {
            final SubLevelContainerHolder holder = (SubLevelContainerHolder) this;
            final SubLevelContainer plotContainer = holder.sable$getPlotContainer();

            if (plotContainer.getLevel() instanceof ServerWorld) {
                final LevelPlot plot = plotContainer.getPlot(new ChunkPos(blockPos));

                if (plot != null) {
                    engine = plot.getLightEngine();
                }
            }
        }

        return engine.getLayerListener(lightLayer).getLightValue(blockPos);
    }

    /**
     * @author RyanH
     * @reason Make brightness queries in plots use the plot light engine
     */
    @Overwrite(aliases = {"func_226659_b_"})
    default int getRawBrightness(final BlockPos blockPos, final int i) {
        WorldLightManager engine = this.getLightEngine();

        if (this instanceof SubLevelContainerHolder) {
            final SubLevelContainerHolder holder = (SubLevelContainerHolder) this;
            final SubLevelContainer plotContainer = holder.sable$getPlotContainer();

            if (plotContainer.getLevel() instanceof ServerWorld) {
                final LevelPlot plot = plotContainer.getPlot(new ChunkPos(blockPos));

                if (plot != null) {
                    engine = plot.getLightEngine();
                }
            }
        }

        return engine.getRawBrightness(blockPos, i);
    }

}
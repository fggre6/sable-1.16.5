package dev.ryanhcode.sable.sublevel.water_occlusion;

import dev.ryanhcode.sable.render.region.SimpleCulledRenderRegion;
import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import dev.ryanhcode.sable.util.BoundedBitVolume3i;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.stream.Collectors;

/**
 * TODO: Re-do all of this state management & how we're interacting with the water occlusion renderer
 */
public class ClientWaterOcclusionContainer extends WaterOcclusionContainer<ClientWaterOcclusionContainer.ClientWaterOcclusionRegion> {
    public ClientWaterOcclusionContainer(final World level) {
        super(level);
    }

    public static ClientWaterOcclusionContainer create(final World level) {
        return new ClientWaterOcclusionContainer(level);
    }

    @Override
    public void removeRegion(final WaterOcclusionRegion region) {
        this.regions.remove(region);

        if (region instanceof ClientWaterOcclusionRegion) {
            final SimpleCulledRenderRegion renderRegion = ((ClientWaterOcclusionRegion) region).renderRegion;
            if (renderRegion != null) {
                WaterOcclusionRenderer.INSTANCE.removeRegion(renderRegion);
            }
        }
    }

    @Override
    public ClientWaterOcclusionRegion addRegion(final BoundedBitVolume3i bitSet) {
        final ClientWaterOcclusionRegion region = new ClientWaterOcclusionRegion(bitSet);
        this.regions.add(region);

        final BoundedBitVolume3i volume = region.getVolume();

        // 1.16.5 / Java 8: Stream.toList() is Java 16+, use Collectors.toList()
        final List<BlockPos> blocks = BlockPos.betweenClosedStream(volume.getMinBlockPos(), volume.getMaxBlockPos())
                .map(BlockPos::immutable).filter(x -> volume.getOccupied(x.getX(), x.getY(), x.getZ()))
                .collect(Collectors.toList());

        region.renderRegion = WaterOcclusionRenderer.INSTANCE.addRegion(blocks);

        return region;
    }

    protected static class ClientWaterOcclusionRegion extends WaterOcclusionRegion {
        private SimpleCulledRenderRegion renderRegion;

        public ClientWaterOcclusionRegion(final BoundedBitVolume3i bitSet) {
            super(bitSet);
        }
    }
}
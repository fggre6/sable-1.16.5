package dev.ryanhcode.sable.render.water_occlusion;

import dev.ryanhcode.sable.render.region.SimpleCulledRenderRegion;
import dev.ryanhcode.sable.render.region.SimpleCulledRenderRegionBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.util.math.BlockPos;

import java.util.Collection;

public class WaterOcclusionRenderRegion extends SimpleCulledRenderRegion {
    public WaterOcclusionRenderRegion(final Collection<BlockPos> blocks) {
        super(blocks);
    }

    @Override
    public SimpleCulledRenderRegionBuilder createMeshBuilder(final int gridSize) {
        return new SimpleCulledRenderRegionBuilder(gridSize);
    }

    @Override
    public VertexFormat getVertexFormat() {
        return DefaultVertexFormats.POSITION;
    }
}
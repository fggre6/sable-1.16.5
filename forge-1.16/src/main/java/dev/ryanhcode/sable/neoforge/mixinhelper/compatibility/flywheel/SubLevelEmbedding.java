package dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.flywheel;

import dev.engine_room.flywheel.api.visualization.VisualEmbedding;
import net.minecraft.tileentity.TileEntity;

import java.util.List;

public final class SubLevelEmbedding {
    private final VisualEmbedding embedding;
    private final List<TileEntity> blockEntities;
    private int latestSkyLightScale;

    public SubLevelEmbedding(final VisualEmbedding embedding, final List<TileEntity> blockEntities, final int latestSkyLightScale) {
        this.embedding = embedding;
        this.blockEntities = blockEntities;
        this.latestSkyLightScale = latestSkyLightScale;
    }

    public VisualEmbedding embedding() {
        return this.embedding;
    }

    public List<TileEntity> blockEntities() {
        return this.blockEntities;
    }

    public int latestSkyLightScale() {
        return this.latestSkyLightScale;
    }

    public void setLatestSkyLightScale(final int latestSkyLightScale) {
        this.latestSkyLightScale = latestSkyLightScale;
    }

    @Override
    public String toString() {
        return "SubLevelEmbedding[" +
                "embedding=" + this.embedding + ", " +
                "blockEntities=" + this.blockEntities + ", " +
                "latestSkyLightScale=" + this.latestSkyLightScale + ']';
    }
}
package dev.ryanhcode.sable.sublevel.plot;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.lighting.WorldLightManager;

public class ClientLevelPlot extends LevelPlot {
    public ClientLevelPlot(final SubLevelContainer plotContainer, final int x, final int z, final int logSize, final ClientSubLevel subLevel) {
        super(plotContainer, x, z, logSize, subLevel);
    }

    @Override
    public WorldLightManager getLightEngine() {
        return this.getSubLevel().getLevel().getLightEngine();
    }

    @Override
    public ClientSubLevel getSubLevel() {
        return (ClientSubLevel) super.getSubLevel();
    }

    @Override
    protected void onRemoveChunkHolder(final Chunk levelChunk) {
        ((ClientWorld) levelChunk.getLevel()).unload(levelChunk);
    }
}

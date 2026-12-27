package dev.ryanhcode.sable.sublevel.plot;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.world.LightType;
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
        final ChunkPos pos = levelChunk.getPos();
        final ClientWorld clientLevel = (ClientWorld) levelChunk.getLevel();
        final WorldLightManager engine = clientLevel.getLightEngine();

        clientLevel.unload(levelChunk);

        // 1.16.5: the client plot shares the main world's WorldLightManager. If we don't
        // clear the light data written for plot chunks, the darkened/occluded sky light
        // stays in the main-world light engine after the sub-level is removed, leaving a
        // permanent "shadow" in the area the sub-level used to occupy.
        engine.retainData(pos, false);
        engine.enableLightSources(pos, false);
        for (int idx = -1; idx < 17; idx++) {
            engine.queueSectionData(LightType.BLOCK, SectionPos.of(pos, idx), null, false);
            engine.queueSectionData(LightType.SKY, SectionPos.of(pos, idx), null, false);
        }
        for (int idx = 0; idx < 16; idx++) {
            engine.updateSectionStatus(SectionPos.of(pos, idx), true);
        }
        engine.runUpdates(Integer.MAX_VALUE, true, true);
    }
}

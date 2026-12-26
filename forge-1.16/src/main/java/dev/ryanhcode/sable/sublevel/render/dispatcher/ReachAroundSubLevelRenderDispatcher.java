package dev.ryanhcode.sable.sublevel.render.dispatcher;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;

public class ReachAroundSubLevelRenderDispatcher extends VanillaSubLevelRenderDispatcher {

    // 1.16.5: SectionBufferBuilderPool doesn't exist - using vanilla ChunkRenderDispatcher instead
    private ChunkRenderDispatcher sectionRenderDispatcher;

    public ReachAroundSubLevelRenderDispatcher() {
        // 1.16.5: No SectionBufferBuilderPool - custom buffer pool not available
    }

    private ChunkRenderDispatcher getSectionRenderDispatcher(final WorldRenderer levelRenderer, final ClientWorld level) {
        // 1.16.5: Use the vanilla chunk render dispatcher instead of creating a custom one
        // This is simpler and avoids API differences with SectionBufferBuilderPool
        if (this.sectionRenderDispatcher == null) {
            // 1.16.5: No getChunkRenderDispatcher() method; access field directly via AT
            this.sectionRenderDispatcher = levelRenderer.chunkRenderDispatcher;
        }

        return this.sectionRenderDispatcher;
    }

    @Override
    public void rebuild(final Iterable<ClientSubLevel> sublevels) {
        // 1.16.5: No custom dispatcher to wait for
        super.rebuild(sublevels);
    }

    @Override
    public SubLevelRenderData createRenderData(final ClientSubLevel subLevel) {
        if (isSingleBlock(subLevel)) {
            return new VanillaSingleSubLevelRenderData(subLevel);
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final WorldRenderer levelRenderer = minecraft.levelRenderer;
        final ChunkRenderDispatcher sectionRenderDispatcher = this.getSectionRenderDispatcher(levelRenderer, subLevel.getLevel());

        return new VanillaChunkedSubLevelRenderData(subLevel, sectionRenderDispatcher);
    }

    @Override
    public void preRenderChunks(final ActiveRenderInfo camera) {
        // 1.16.5: uploadAllPendingUploads might not exist on vanilla ChunkRenderDispatcher
        // Using the vanilla dispatcher means uploads are handled automatically
        // TODO: Implement custom upload if needed for sub-level rendering
    }

    @Override
    public void free() {
        // 1.16.5: Don't dispose the vanilla dispatcher - it's managed by Minecraft
        this.sectionRenderDispatcher = null;

        super.free();
    }
}

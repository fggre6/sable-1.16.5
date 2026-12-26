package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

public class ClientboundFinalizeSubLevelPacket implements SableTCPPacket  {
    private final long plotCoordinate;

    public ClientboundFinalizeSubLevelPacket(long plotCoordinate) {
        this.plotCoordinate = plotCoordinate;
    }

    public long plotCoordinate() { return this.plotCoordinate; }


    public static final CustomPacketPayload.Type<ClientboundFinalizeSubLevelPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("finalize_sub_level"));

    public static final StreamCodec<PacketBuffer, ClientboundFinalizeSubLevelPacket> CODEC = StreamCodec.of((buf, value) ->
            value.write(buf), ClientboundFinalizeSubLevelPacket::read);

    private void write(final PacketBuffer buf) {
        buf.writeLong(this.plotCoordinate);
    }

    private static ClientboundFinalizeSubLevelPacket read(final PacketBuffer buf) {
        return new ClientboundFinalizeSubLevelPacket(buf.readLong());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void encode(PacketBuffer buf) {
        write(buf);
    }

    @Override
    public void handle(final PacketContext context) {
        final World level = context.level();

        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("FINALIZE-CLIENT",
                "Finalize.handle: level=%s, plotCoord=(%d,%d)",
                level == null ? "NULL" : level.dimension().location(),
                ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate));

        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("FINALIZE-CLIENT", "ERROR: container is NULL");
            return;
        }

        final SubLevel subLevel = container.getSubLevel(ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate));
        if (!(subLevel instanceof ClientSubLevel)) {
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("FINALIZE-CLIENT",
                    "ERROR: subLevel=%s is not ClientSubLevel", subLevel == null ? "NULL" : subLevel.getClass().getSimpleName());
            return;
        }

        final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
        final dev.ryanhcode.sable.companion.math.BoundingBox3ic bounds = clientSubLevel.getPlot().getBoundingBox();
        final java.util.Collection<dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder> plotChunks = clientSubLevel.getPlot().getLoadedChunks();
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("FINALIZE-CLIENT",
                "Before: plot=(%d,%d), finalized=%s, renderData=%s, bounds=[(%d,%d,%d)->(%d,%d,%d)], chunks=%d",
                ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate),
                clientSubLevel.isFinalized(),
                clientSubLevel.getRenderData() == null ? "null" : clientSubLevel.getRenderData().getClass().getSimpleName(),
                bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ(),
                plotChunks.size());
        for (dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder holder : plotChunks) {
            final net.minecraft.world.chunk.Chunk c = holder.getChunk();
            int blockCount = 0;
            for (net.minecraft.world.chunk.ChunkSection section : c.getSections()) {
                if (section == null || section.isEmpty()) continue;
                int sec = 0;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                    if (!section.getBlockState(x, y, z).isAir()) sec++;
                blockCount += sec;
            }
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("FINALIZE-CLIENT",
                    "  PlotChunk holder local=(%d,%d), blocks=%d", holder.getPos().x, holder.getPos().z, blockCount);
        }

        clientSubLevel.setFinalized();
        // Render data was already created in StartTracking (matching high version).
        // Just mark as finalized so rendering begins.
        clientSubLevel.updateRenderData();

        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("FINALIZE-CLIENT",
                "After: plot=(%d,%d), finalized=%s, renderData=%s, isSingleBlock=%s",
                ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate),
                clientSubLevel.isFinalized(),
                clientSubLevel.getRenderData() == null ? "null" : clientSubLevel.getRenderData().getClass().getSimpleName(),
                dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher.isSingleBlock(clientSubLevel));
    }
}
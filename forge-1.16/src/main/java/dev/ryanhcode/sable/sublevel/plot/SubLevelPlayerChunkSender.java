package dev.ryanhcode.sable.sublevel.plot;

import net.minecraft.network.IPacket;
import net.minecraft.client.network.play.IClientPlayNetHandler;
import net.minecraft.network.DebugPacketSender;
import net.minecraft.network.play.server.SChunkDataPacket;
import net.minecraft.network.play.server.SUpdateLightPacket;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.lighting.WorldLightManager;

import java.util.function.Consumer;

public class SubLevelPlayerChunkSender {

    /**
     * A version of {@link net.minecraft.server.network.PlayerChunkSender} that uses the plots light engine.
     * In 1.16.5, chunk data and light are sent as separate packets (SChunkDataPacket + SUpdateLightPacket).
     */
    public static void sendChunk(final Consumer<IPacket<? super IClientPlayNetHandler>> listener, final WorldLightManager lightEngine, final Chunk chunk) {
        // 1.16.5: SChunkDataPacket(Chunk, int) - second param is bitmask of sections with data
        // Use 0xFFFF (all 16 sections) as a simple full chunk send
        listener.accept(new SChunkDataPacket(chunk, 0xFFFF));
        listener.accept(new SUpdateLightPacket(chunk.getPos(), lightEngine, true));
    }

    /**
     * A version of {@link net.minecraft.server.network.PlayerChunkSender} that uses the plots light engine
     */
    public static void sendChunkPoiData(final ServerWorld level, final Chunk chunk) {
        final ChunkPos chunkPos = chunk.getPos();
        DebugPacketSender.sendPoiPacketsForChunk(level, chunkPos);
    }

}
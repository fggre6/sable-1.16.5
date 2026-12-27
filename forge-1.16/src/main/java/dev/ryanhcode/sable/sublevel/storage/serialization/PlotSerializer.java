package dev.ryanhcode.sable.sublevel.storage.serialization;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.ChunkPrimerWrapper;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.storage.ChunkSerializer;
import net.minecraft.world.server.ChunkHolder;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector2i;

/**
 * 1.16.5 plot serialization helper.
 * <p>
 * The 1.21 version of {@link ServerLevelPlot} owned {@code save()}/{@code load(CompoundNBT)}.
 * Those methods do not exist in the 1.16.5 port yet, so the storage layer serializes the
 * plot's loaded chunks itself using {@link ChunkSerializer} and the public plot API.
 */
final class PlotSerializer {
    private static final int DATA_VERSION = 1;

    private PlotSerializer() {
    }

    public static @NotNull CompoundNBT save(final @NotNull ServerLevelPlot plot) {
        final CompoundNBT tag = new CompoundNBT();
        final ServerSubLevel subLevel = plot.getSubLevel();
        final ServerWorld level = subLevel.getLevel();
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container == null) {
            throw new IllegalStateException("Cannot save sub-level plot without a sub-level container");
        }

        final Vector2i origin = container.getOrigin();
        tag.putInt("plot_x", plot.plotPos.x - origin.x);
        tag.putInt("plot_z", plot.plotPos.z - origin.y);
        tag.putInt("log_size", container.getLogPlotSize());
        tag.putInt("data_version", DATA_VERSION);

        // Preserve the plot biome if we can derive it from one of the loaded chunks.
        final Biome biome = findPlotBiome(plot);
        if (biome != null) {
            final ResourceLocation biomeLocation = ForgeRegistries.BIOMES.getKey(biome);
            if (biomeLocation != null) {
                tag.putString("biome", biomeLocation.toString());
            }
        }

        final CompoundNBT chunks = new CompoundNBT();
        for (final PlotChunkHolder holder : plot.getLoadedChunks()) {
            final Chunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }

            final ChunkPos global = holder.getPos();
            final ChunkPos local = plot.toLocal(global);
            final CompoundNBT chunkTag = ChunkSerializer.write(level, chunk);

            // Light is recomputed by the plot light engine when loading, and saving it from the
            // main world light engine would read the wrong light data.
            final CompoundNBT levelTag = chunkTag.getCompound("Level");
            levelTag.putBoolean("isLightOn", false);

            chunks.put(String.valueOf(ChunkPos.asLong(local.x, local.z)), chunkTag);
        }
        tag.put("chunks", chunks);

        return tag;
    }

    public static void load(final @NotNull ServerLevelPlot plot, final @NotNull CompoundNBT tag) {
        final ServerSubLevel subLevel = plot.getSubLevel();
        final ServerWorld level = subLevel.getLevel();
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container == null) {
            throw new IllegalStateException("Cannot load sub-level plot without a sub-level container");
        }

        final int logSize = tag.getInt("log_size");
        if (logSize != container.getLogPlotSize()) {
            throw new IllegalArgumentException("Log size mismatch");
        }

        final int dataVersion = tag.contains("data_version") ? tag.getInt("data_version") : 0;
        if (dataVersion < 0 || dataVersion > DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported version: " + dataVersion);
        }

        if (tag.contains("biome")) {
            try {
                final ResourceLocation biomeLocation = new ResourceLocation(tag.getString("biome"));
                plot.setBiome(RegistryKey.create(Registry.BIOME_REGISTRY, biomeLocation));
            } catch (final Exception e) {
                Sable.LOGGER.warn("Failed to read sub-level plot biome '{}'", tag.getString("biome"), e);
            }
        }

        final CompoundNBT chunks = tag.getCompound("chunks");
        for (final String key : chunks.getAllKeys()) {
            final long packedLocal = Long.parseLong(key);
            final ChunkPos local = new ChunkPos(ChunkPos.getX(packedLocal), ChunkPos.getZ(packedLocal));
            final ChunkPos global = plot.toGlobal(local);
            final CompoundNBT chunkTag = chunks.getCompound(key);

            final ChunkPrimer primer = ChunkSerializer.read(
                    level,
                    level.getStructureManager(),
                    level.getPoiManager(),
                    global,
                    chunkTag
            );

            final Chunk chunk;
            if (primer instanceof ChunkPrimerWrapper) {
                chunk = ((ChunkPrimerWrapper) primer).getWrapped();
            } else {
                chunk = new Chunk(level, primer);
            }

            chunk.setFullStatus(() -> ChunkHolder.LocationType.ENTITY_TICKING);

            final PlotChunkHolder holder = PlotChunkHolder.create(level, global, plot.getLightEngine(), chunk);
            plot.addChunkHolder(local, holder, true);
        }

        // Make sure lighting is complete before registering sections with the physics pipeline.
        do {
            plot.getLightEngine().runUpdates(Integer.MAX_VALUE, true, true);
        } while (plot.getLightEngine().hasLightWork());

        final ServerSubLevelContainer serverContainer = (ServerSubLevelContainer) container;
        final SubLevelPhysicsSystem physicsSystem = serverContainer.physicsSystem();
        final BlockState air = Blocks.AIR.defaultBlockState();

        for (final PlotChunkHolder holder : plot.getLoadedChunks()) {
            final Chunk chunk = holder.getChunk();
            if (chunk == null) {
                continue;
            }

            final ChunkPos global = holder.getPos();
            final ChunkSection[] sections = chunk.getSections();

            for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
                final ChunkSection section = sections[sectionIndex];
                if (section == null || section.isEmpty()) {
                    continue;
                }

                final int baseX = global.getMinBlockX();
                final int baseY = sectionIndex << 4;
                final int baseZ = global.getMinBlockZ();

                for (int x = 0; x < 16; x++) {
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            final BlockState state = section.getBlockState(x, y, z);
                            if (!state.isAir()) {
                                physicsSystem.updateMassDataFromBlockChange(
                                        subLevel,
                                        new BlockPos(baseX + x, baseY + y, baseZ + z),
                                        air,
                                        state,
                                        false
                                );
                            }
                        }
                    }
                }

                // 1.16.5: pass uploadDataIfGlobal=false here. During save-load, the Rust
                // level_colliders body may not yet be registered for this sub-level's id,
                // and Rapier3D.addChunk would panic on level_colliders.get_mut(id).unwrap().
                // Chunk voxel data still enters main_level_chunks; live block changes upload
                // collider data via handleBlockChange().
                physicsSystem.getPipeline().handleChunkSectionAddition(section, global.x, sectionIndex, global.z, false);
            }
        }

        plot.updateBoundingBox();
        subLevel.updateMergedMassData(1.0f);
        physicsSystem.getPipeline().onStatsChanged(subLevel);
    }

    private static Biome findPlotBiome(final ServerLevelPlot plot) {
        for (final PlotChunkHolder holder : plot.getLoadedChunks()) {
            final Chunk chunk = holder.getChunk();
            if (chunk != null && chunk.getBiomes() != null) {
                return chunk.getBiomes().getNoiseBiome(0, 0, 0);
            }
        }
        return null;
    }
}

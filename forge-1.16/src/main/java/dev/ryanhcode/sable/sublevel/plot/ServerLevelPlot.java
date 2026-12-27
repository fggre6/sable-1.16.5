package dev.ryanhcode.sable.sublevel.plot;

import dev.ryanhcode.sable.Sable;
// TODO: restore when lift providers are available
// import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
// import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
// import dev.ryanhcode.sable.api.sublevel.KinematicContraption;
// import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
// import dev.ryanhcode.sable.index.SableTags;
// import dev.ryanhcode.sable.platform.SableChunkEventPlatform;
// import dev.ryanhcode.sable.platform.SablePlotPlatform;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
// import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
// import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
// import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
// import it.unimi.dsi.fastutil.objects.ObjectCollection;
// import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.nbt.*;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.server.ChunkHolder;
import net.minecraft.world.server.ServerChunkProvider;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.LightType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeContainer;
import net.minecraft.world.biome.Biomes;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.*;
import net.minecraft.world.chunk.storage.ChunkSerializer;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.lighting.WorldLightManager;
import net.minecraft.fluid.Fluid;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.EmptyTickList;
import net.minecraft.world.chunk.AbstractChunkProvider;
import net.minecraft.util.palette.PalettedContainer;
import net.minecraft.util.palette.UpgradeData;

import java.util.*;
import java.util.stream.Stream;

/**
 * An allocated &amp; reserved space in a level belonging to a {@link SubLevel}, holding its own chunk grid.
 */
public class ServerLevelPlot extends LevelPlot {
    protected static final int DATA_VERSION = 1;

    /**
     * The light engine for this plot
     */
    protected final WorldLightManager lightEngine;

    // TODO: restore when contraptions are available
    // /**
    //  * All kinematic contraption children
    //  */
    // private final Set<KinematicContraption> contraptions = new ReferenceOpenHashSet<>();
    //
    // /**
    //  * All LiftProviders within this plot.
    //  */
    // private final Long2ObjectMap<BlockSubLevelLiftProvider.LiftProviderContext> liftProviders = new Long2ObjectOpenHashMap<>();

    /**
     * Creates a new plot at the given plot coordinate.
     *
     * @param plotContainer the parent plot container of this level plot
     * @param x             the global X coordinate of the plot, in units of {@code 1 << logSize} chunks
     * @param z             the global Z coordinate of the plot, in units of {@code 1 << logSize} chunks
     * @param logSize       the log_2 of the side length of a plot
     * @param subLevel      the sub-level using this plot
     */
    public ServerLevelPlot(final SubLevelContainer plotContainer, final int x, final int z, final int logSize, final ServerSubLevel subLevel) {
        super(plotContainer, x, z, logSize, subLevel);

        final World level = subLevel.getLevel();
        final WorldLightManager parentLightEngine = level.getLightEngine();
        final AbstractChunkProvider chunkSource = level.getChunkSource();
        // TODO: 1.16.5 - access transformer for blockEngine/skyEngine may not be applied yet
        // For now, assume both engines are enabled
        this.lightEngine = new WorldLightManager(chunkSource, true, true);
    }

    // TODO: restore when contraptions are available
    // /**
    //  * Adds a kinematic contraption to this plot
    //  */
    // public void addContraption(final KinematicContraption contraption) {
    //     this.contraptions.add(contraption);
    // }
    //
    // /**
    //  * Removes a kinematic contraption from this plot
    //  */
    // public void removeContraption(final KinematicContraption contraption) {
    //     this.contraptions.remove(contraption);
    // }
    //
    // /**
    //  * @return all kinematic contraption children
    //  */
    // public Collection<KinematicContraption> getContraptions() {
    //     return this.contraptions;
    // }

    /**
     * Logs loading errors for a plot chunk section
     */
    private static void logLoadingErrors(final ChunkPos chunkPos, final int y, final String errorText) {
        Sable.LOGGER.error("Recoverable errors when loading plot section [{}, {}, {}]: {}", chunkPos.x, y, chunkPos.z, errorText);
    }

    /**
     * Ticks this plot, running lighting updates
     */
    @Override
    public void tick() {
        do {
            this.lightEngine.runUpdates(Integer.MAX_VALUE, true, true);
        } while (this.lightEngine.hasLightWork());

        // TODO: restore when contraptions are available
        // this.contraptions.removeIf(contraption -> !contraption.sable$isValid());
    }

    /**
     * @return the light engine responsible for lighting this plot
     */
    @Override
    public WorldLightManager getLightEngine() {
        return this.lightEngine;
    }

    @Override
    protected void onRemoveChunkHolder(final Chunk levelChunk) {
        final ChunkPos pos = levelChunk.getPos();
        final ServerWorld serverLevel = this.getSubLevel().getLevel();

        // TODO: 1.16.5 - access transformer for ChunkManager fields may not be applied yet
        // if (serverLevel.getChunkSource() instanceof ServerChunkProvider) {
        //     final ServerChunkProvider cache = (ServerChunkProvider) serverLevel.getChunkSource();
        //     cache.chunkMap.updatingChunkMap.remove(pos.toLong());
        //     cache.chunkMap.modified = true;
        // }

        levelChunk.setLoaded(false);

        // TODO: This clears block entities in the chunk, which calls a neoforge extension that notifies block entities they're unloaded and not deleted.
        // Should we be calling this extension?
        serverLevel.unload(levelChunk);

        this.lightEngine.retainData(pos, false);
        this.lightEngine.enableLightSources(pos, false);

        // 1.16.5: section count is 16 (0-256)
        for (int idx = -1; idx < 17; idx++) {
            this.lightEngine.queueSectionData(LightType.BLOCK, SectionPos.of(pos, idx), null, false);
            this.lightEngine.queueSectionData(LightType.SKY, SectionPos.of(pos, idx), null, false);
        }

        for (int idx = 0; idx < 16; idx++) {
            this.lightEngine.updateSectionStatus(SectionPos.of(pos, idx), true);
        }

        // 1.16.5: entityManager.updateChunkStatus not available
    }

    public void setBiome(final RegistryKey<Biome> biome) {
        this.biome = biome;
    }

    private void initializeLight(final Chunk chunk) {
        final ChunkSection[] alevelchunksection = chunk.getSections();
        final World level = chunk.getLevel();
        final ChunkPos pos = chunk.getPos();
        final WorldLightManager lightEngine = this.lightEngine;

        for (int i = 0; i < chunk.getSections().length; i++) {
            final ChunkSection levelchunksection = alevelchunksection[i];
            if (levelchunksection != null && !levelchunksection.isEmpty()) {
                this.lightEngine.updateSectionStatus(SectionPos.of(pos, i), false);
            }
        }

        lightEngine.enableLightSources(pos, chunk.isLightCorrect());
        lightEngine.retainData(pos, false);
    }

    private void correctLight(final Chunk chunk) {
        if (chunk.isLightCorrect()) {
            return;
        }

        this.lightEngine.enableLightSources(chunk.getPos(), true);
        chunk.setLightCorrect(true);
    }

    private void lightChunk(final Chunk chunk) {
        this.initializeLight(chunk);
        this.correctLight(chunk);
    }

    /**
     * Sets a chunk at the local position in the plot
     *
     * @param localChunkPos      the local chunk position in the plot
     * @param holder             the chunk holder to add
     * @param initializeLighting whether to initialize lighting for the chunk
     */
    @Override
    public void addChunkHolder(final ChunkPos localChunkPos, final PlotChunkHolder holder, final boolean initializeLighting) {
        final ServerWorld level = this.getSubLevel().getLevel();

        final ChunkPos globalChunkPos = this.toGlobal(localChunkPos);
        final Chunk chunk = holder.getChunk();

        // Update the chunk map if one exists
        // TODO: 1.16.5 - PlotChunkHolder is not ChunkHolder, skip updating chunk map for now
        // final ServerChunkProvider cache = level.getChunkSource();
        // cache.chunkMap.updatingChunkMap.put(globalChunkPos.toLong(), holder);
        // cache.chunkMap.modified = true;

        super.addChunkHolder(localChunkPos, holder, initializeLighting);

        chunk.setLightCorrect(false);

        // light chunk
        if (initializeLighting) {
            this.lightChunk(chunk);
        }

        // TODO: 1.16.5 - setFullStatus may not exist on Chunk
        // chunk.setFullStatus(holder::getFullStatus);
        chunk.runPostLoad();
        chunk.setLoaded(true);

        // 1.16.5: entityManager.updateChunkStatus and onFullChunkStatusChange not available

        do {
            this.lightEngine.runUpdates(Integer.MAX_VALUE, true, true);
        } while (this.lightEngine.hasLightWork());

        // 1.16.5: upload this sub-level chunk's voxel sections into the sub-level rigid body's
        // own octree (global=false, plot != null -> body.insert_chunk). Without this the dynamic
        // body's octree is empty, find_collision_pairs finds no pairs, and the sub-level falls
        // straight through the main-world ground. Matches 1.21 ServerLevelPlot.addChunkHolder.
        final SubLevelPhysicsSystem physicsSystem = ((ServerSubLevelContainer) this.container).physicsSystem();
        final ChunkSection[] sections = chunk.getSections();
        boolean hasSolid = false;
        for (int i = 0; i < sections.length; i++) {
            final ChunkSection section = sections[i];
            if (section != null && !section.isEmpty()) {
                hasSolid = true;
                break;
            }
        }
        if (hasSolid) {
            for (int i = 0; i < sections.length; i++) {
                final ChunkSection section = sections[i];
                if (section == null || section.isEmpty()) {
                    continue;
                }
                final int sectionY = section.bottomBlockY() >> 4;
                physicsSystem.getPipeline().handleChunkSectionAddition(section, globalChunkPos.x, sectionY, globalChunkPos.z, true);
            }
        }

        for (final ServerPlayerEntity player : this.container.getPlayersTracking(globalChunkPos)) {
            SubLevelPlayerChunkSender.sendChunk(player.connection::send, this.lightEngine, chunk);
            SubLevelPlayerChunkSender.sendChunkPoiData(level, chunk);
        }
    }


    /**
     * Deletes all entities in the plot.
     * <p>
     * In 1.16.5, sub-levels do not have their own entity section manager, so we iterate
     * the chunk's entity sections directly. Entities that should be destroyed with the
     * sub-level are removed; otherwise they are kicked out to the parent world.
     */
    public void kickAllEntities() {
        final ServerSubLevel subLevel = this.getSubLevel();
        final ServerWorld level = subLevel.getLevel();

        for (final PlotChunkHolder chunkHolder : this.getLoadedChunks()) {
            final Chunk chunk = chunkHolder.getChunk();
            // 1.16.5: Chunk#getEntitySections returns ClassInheritanceMultiMap[]
            final ClassInheritanceMultiMap<Entity>[] entitySections = chunk.getEntitySections();
            for (final ClassInheritanceMultiMap<Entity> entitySection : entitySections) {
                // Copy to a new list to avoid ConcurrentModificationException when removing
                final List<Entity> entities = new java.util.ArrayList<>(entitySection);
                for (final Entity entity : entities) {
                    // Remove the entity from the chunk section first
                    entitySection.remove(entity);
                    // Then either remove it or add it to the parent world
                    // 1.16.5: no SableTags.DESTROY_WITH_SUB_LEVEL tag available, so kick all entities
                    try {
                        level.addFreshEntity(entity);
                    } catch (final Exception ignored) {
                        // Fall back to removal if the entity can't be added to the parent world
                        entity.remove();
                    }
                }
            }
        }
    }

    /**
     * Destroys all blocks within the plot
     */
    public void destroyAllBlocks() {
        if (this.localBounds == null || this.localBounds == BoundingBox3i.EMPTY) {
            return;
        }

        final World level = this.getSubLevel().getLevel();
        final BoundingBox3i bounds = this.localBounds;

        for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
            for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
                for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                    final BlockPos pos = new BlockPos(x, y, z);

                    level.destroyBlock(pos, true);
                }
            }
        }
    }

    /**
     * Adds a new, empty chunk at the given global chunk position.
     * Does not initialize light, as this chunk is expected to be populated and for light to be initialized afterwards.
     */
    private void newNonLitChunk(final ChunkPos pos) {
        final World level = this.container.getLevel();

        final int sectionCount = 16;
        final ChunkSection[] sections = new ChunkSection[sectionCount];

        for (int i = 0; i < sectionCount; ++i) {
            sections[i] = new ChunkSection(i << 4);
        }

        final net.minecraft.world.biome.Biome biomeValue = net.minecraftforge.registries.ForgeRegistries.BIOMES.getValue(this.biome.location());
        // 1.16.5 BiomeContainer uses BIOMES_SIZE (= 1024), not 16x16x16 (= 4096).
        final net.minecraft.world.biome.Biome[] biomeArray = new net.minecraft.world.biome.Biome[BiomeContainer.BIOMES_SIZE];
        for (int i = 0; i < biomeArray.length; ++i) {
            biomeArray[i] = biomeValue;
        }
        final BiomeContainer biomeContainer = new BiomeContainer(net.minecraft.util.registry.WorldGenRegistries.BIOME, biomeArray);
        final Chunk chunk = new Chunk(level, pos, biomeContainer, UpgradeData.EMPTY, EmptyTickList.empty(), EmptyTickList.empty(), 0L, sections, null);
        this.newChunk(pos, chunk, false);
    }

    // TODO: restore full save/load when all dependencies are available
    // /**
    //  * Serializes this plot &amp; all loaded chunks to an NBT tag
    //  */
    // public CompoundNBT save() {
    //     ...
    // }
    //
    // /**
    //  * Deserializes a plot from an NBT tag
    //  */
    // public void load(final CompoundNBT tag) {
    //     ...
    // }

    // TODO: restore when lift providers are available
    // /**
    //  * Handles a change in block-state in the plot at global block position x, y, z.
    //  *
    //  * @param state the new block-state
    //  */
    // @Override
    // public void onBlockChange(final BlockPos pos, final BlockState state) {
    //     super.onBlockChange(pos, state);
    //
    //     this.liftProviders.remove(pos.asLong());
    //
    //     if (state.getBlock() instanceof BlockSubLevelLiftProvider) {
    //         final BlockSubLevelLiftProvider prov = (BlockSubLevelLiftProvider) state.getBlock();
    //         this.liftProviders.put(pos.asLong(), new BlockSubLevelLiftProvider.LiftProviderContext(pos, state, Vector3d.atLowerCornerOf(prov.sable$getNormal(state).getNormal())));
    //     }
    // }
    //
    // /**
    //  * Gets all lift providers
    //  */
    // public ObjectCollection<BlockSubLevelLiftProvider.LiftProviderContext> getLiftProviders() {
    //     return this.liftProviders.values();
    // }

    /**
     * @return the sub-level using this plot.
     */
    @Override
    public ServerSubLevel getSubLevel() {
        return (ServerSubLevel) super.getSubLevel();
    }
}

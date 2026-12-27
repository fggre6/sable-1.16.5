package dev.ryanhcode.sable.sublevel.plot;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeManager;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.chunk.AbstractChunkProvider;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.DimensionType;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.lighting.WorldLightManager;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.world.storage.IWorldInfo;
import net.minecraft.world.ITickList;
import net.minecraft.util.math.AxisAlignedBB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/**
 * A utility for a {@link LevelPlot} that places (0, 0, 0) at the plot center.
 * 
 * TODO: Phase 2 - restore full IWorld/IServerWorld implementation
 * Currently a simplified version for skeleton compilation.
 * Does not implement IWorld/IServerWorld yet due to 1.16.5 API differences.
 */
public class EmbeddedPlotLevelAccessor {

    /**
     * The plot that this level accessor is embedded in
     */
    private final LevelPlot plot;

    /**
     * The center of the plot
     */
    private final BlockPos center;

    /**
     * The center chunk of the plot
     */
    private final ChunkPos centerChunk;

    /**
     * The level of the plot
     */
    private final World level;

    /**
     * Creates a new embedded plot level accessor
     *
     * @param plot The plot to embed
     */
    public EmbeddedPlotLevelAccessor(final LevelPlot plot) {
        this.plot = plot;
        this.level = plot.getSubLevel().getLevel();
        this.center = plot.getCenterBlock();
        this.centerChunk = plot.getCenterChunk();
    }

    public float getShade(final Direction direction, final boolean bl) {
        return this.level.getShade(direction, bl);
    }

    public WorldLightManager getLightEngine() {
        return this.level.getLightEngine();
    }

    public WorldBorder getWorldBorder() {
        return this.level.getWorldBorder();
    }

    /**
     * Resolves the plot chunk holding a global block position, creating it on demand.
     * 1.16.5 routes level.setBlock through ServerChunkProvider which would generate a
     * native world chunk at the far-away plot coordinates instead of the plot's own chunk.
     */
    private @Nullable net.minecraft.world.chunk.Chunk resolvePlotChunk(final BlockPos globalPos) {
        final ChunkPos global = new ChunkPos(globalPos);
        final ChunkPos local = this.plot.toLocal(global);
        net.minecraft.world.chunk.Chunk chunk = this.plot.getChunk(local);
        if (chunk == null) {
            this.plot.newEmptyChunk(global);
            chunk = this.plot.getChunk(local);
        }
        return chunk;
    }

    public @Nullable TileEntity getBlockEntity(final BlockPos blockPos) {
        final BlockPos globalPos = blockPos.offset(this.center);
        final net.minecraft.world.chunk.Chunk chunk = this.resolvePlotChunk(globalPos);
        return chunk != null ? chunk.getBlockEntity(globalPos) : null;
    }

    public BlockState getBlockState(final BlockPos blockPos) {
        final BlockPos globalPos = blockPos.offset(this.center);
        final net.minecraft.world.chunk.Chunk chunk = this.resolvePlotChunk(globalPos);
        return chunk != null ? chunk.getBlockState(globalPos) : net.minecraft.block.Blocks.AIR.defaultBlockState();
    }

    public FluidState getFluidState(final BlockPos blockPos) {
        final BlockPos globalPos = blockPos.offset(this.center);
        final net.minecraft.world.chunk.Chunk chunk = this.resolvePlotChunk(globalPos);
        return chunk != null ? chunk.getFluidState(globalPos) : net.minecraft.fluid.Fluids.EMPTY.defaultFluidState();
    }

    public List<Entity> getEntities(@Nullable final Entity entity, final AxisAlignedBB aABB, final Predicate<? super Entity> predicate) {
        return this.level.getEntities(entity, aABB.move(this.center.getX(), this.center.getY(), this.center.getZ()), predicate);
    }

    public List<? extends PlayerEntity> players() {
        return this.level.players();
    }

    public @Nullable IChunk getChunk(final int i, final int j, final ChunkStatus chunkStatus, final boolean bl) {
        final ChunkPos global = new ChunkPos(i + this.centerChunk.x, j + this.centerChunk.z);
        return this.plot.getChunk(this.plot.toLocal(global));
    }

    public ITickList<Block> getBlockTicks() {
        return this.level.getBlockTicks();
    }

    public ITickList<Fluid> getLiquidTicks() {
        return this.level.getLiquidTicks();
    }

    public IWorldInfo getLevelData() {
        return this.level.getLevelData();
    }

    public DifficultyInstance getCurrentDifficultyAt(final BlockPos blockPos) {
        return this.level.getCurrentDifficultyAt(blockPos.offset(this.center));
    }

    public @Nullable net.minecraft.server.MinecraftServer getServer() {
        return this.level.getServer();
    }

    public AbstractChunkProvider getChunkSource() {
        return this.level.getChunkSource();
    }

    public boolean hasChunk(final int i, final int j) {
        final ChunkPos global = new ChunkPos(i + this.centerChunk.x, j + this.centerChunk.z);
        return this.plot.getChunk(this.plot.toLocal(global)) != null;
    }

    public Random getRandom() {
        return this.level.getRandom();
    }

    public void playSound(@Nullable final PlayerEntity player, final BlockPos blockPos, final SoundEvent soundEvent, final SoundCategory soundSource, final float f, final float g) {
        this.level.playSound(player, blockPos.offset(this.center), soundEvent, soundSource, f, g);
    }

    public void addParticle(final net.minecraft.particles.IParticleData particleOptions, final double d, final double e, final double f, final double g, final double h, final double i) {
        this.level.addParticle(particleOptions, d + this.center.getX(), e + this.center.getY(), f + this.center.getZ(), g, h, i);
    }

    public void levelEvent(@Nullable final PlayerEntity player, final int i, final BlockPos blockPos, final int j) {
        this.level.levelEvent(player, i, blockPos.offset(this.center), j);
    }

    public int getHeight(final Heightmap.Type types, final int i, final int j) {
        return this.level.getHeight(types, i + this.center.getX(), j + this.center.getZ());
    }

    public int getSkyDarken() {
        return this.level.getSkyDarken();
    }

    public BiomeManager getBiomeManager() {
        return this.level.getBiomeManager();
    }

    public Biome getUncachedNoiseBiome(final int i, final int j, final int k) {
        return this.level.getUncachedNoiseBiome(i + this.center.getX(), j + this.center.getY(), k + this.center.getZ());
    }

    public boolean isClientSide() {
        return this.level.isClientSide();
    }

    /**
     * @deprecated
     */
    @Deprecated
    public int getSeaLevel() {
        return this.level.getSeaLevel();
    }

    public DimensionType dimensionType() {
        return this.level.dimensionType();
    }

    public boolean isStateAtPosition(final BlockPos blockPos, final Predicate<BlockState> predicate) {
        return this.level.isStateAtPosition(blockPos.offset(this.center), predicate);
    }

    public boolean setBlock(final BlockPos blockPos, final BlockState blockState, final int i, final int j) {
        final BlockPos globalPos = blockPos.offset(this.center);
        final net.minecraft.world.chunk.Chunk chunk = this.resolvePlotChunk(globalPos);
        if (chunk == null) {
            return false;
        }
        final BlockState oldState = chunk.setBlockState(globalPos, blockState, (i & 64) != 0);
        if (oldState == null) {
            return false;
        }
        // 1.16.5: light updates for plot chunks are handled by the plot's own light
        // engine / packet sender; do not queue them on the main world's light engine.
        return true;
    }

    public boolean removeBlock(final BlockPos blockPos, final boolean bl) {
        return this.setBlock(blockPos, net.minecraft.block.Blocks.AIR.defaultBlockState(), 3, 512);
    }

    public boolean destroyBlock(final BlockPos blockPos, final boolean bl, @Nullable final Entity entity, final int i) {
        return this.removeBlock(blockPos, bl);
    }

    public World getLevel() {
        return this.level;
    }

    public BlockPos getCenter() {
        return this.center;
    }

    public ChunkPos getCenterChunk() {
        return this.centerChunk;
    }

    public LevelPlot getPlot() {
        return this.plot;
    }
}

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

    public @Nullable TileEntity getBlockEntity(final BlockPos blockPos) {
        return this.level.getBlockEntity(blockPos.offset(this.center));
    }

    public BlockState getBlockState(final BlockPos blockPos) {
        return this.level.getBlockState(blockPos.offset(this.center));
    }

    public FluidState getFluidState(final BlockPos blockPos) {
        return this.level.getFluidState(blockPos.offset(this.center));
    }

    public List<Entity> getEntities(@Nullable final Entity entity, final AxisAlignedBB aABB, final Predicate<? super Entity> predicate) {
        return this.level.getEntities(entity, aABB.move(this.center.getX(), this.center.getY(), this.center.getZ()), predicate);
    }

    public List<? extends PlayerEntity> players() {
        return this.level.players();
    }

    public @Nullable IChunk getChunk(final int i, final int j, final ChunkStatus chunkStatus, final boolean bl) {
        return this.level.getChunk(i + this.centerChunk.x, j + this.centerChunk.z, chunkStatus, bl);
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
        return this.level.hasChunk(i + this.centerChunk.x, j + this.centerChunk.z);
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
        return this.level.setBlock(blockPos.offset(this.center), blockState, i, j);
    }

    public boolean removeBlock(final BlockPos blockPos, final boolean bl) {
        return this.level.removeBlock(blockPos.offset(this.center), bl);
    }

    public boolean destroyBlock(final BlockPos blockPos, final boolean bl, @Nullable final Entity entity, final int i) {
        return this.level.destroyBlock(blockPos.offset(this.center), bl, entity, i);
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

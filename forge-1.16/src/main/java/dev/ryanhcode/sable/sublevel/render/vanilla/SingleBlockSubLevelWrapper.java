package dev.ryanhcode.sable.sublevel.render.vanilla;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.LightType;
import net.minecraft.block.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.world.lighting.WorldLightManager;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class SingleBlockSubLevelWrapper implements IBlockDisplayReader {

    private ClientWorld level;
    private final BlockPos.Mutable globalPos;
    private final BlockPos.Mutable localPos;
    private BlockState state;

    public SingleBlockSubLevelWrapper() {
        this.globalPos = new BlockPos.Mutable();
        this.localPos = new BlockPos.Mutable();
    }

    public void setup(final ClientWorld level, final double x, final double y, final double z, final BlockPos localPos, final BlockState state) {
        this.level = level;
        this.globalPos.set(x, y, z);
        this.localPos.set(localPos);
        this.state = state;
    }

    public void clear() {
        this.level = null;
    }

    @Override
    public float getShade(final Direction direction, final boolean bl) {
        return this.level.getShade(direction, bl);
    }

    @Override
    public @NotNull WorldLightManager getLightEngine() {
        return this.level.getLightEngine();
    }

    @Override
    public int getBrightness(final LightType lightLayer, final BlockPos pos) {
        return this.getLightEngine().getLayerListener(lightLayer).getLightValue(this.globalPos);
    }

    @Override
    public int getRawBrightness(final BlockPos pos, final int i) {
        return this.getLightEngine().getRawBrightness(this.globalPos, i);
    }

    @Override
    public boolean canSeeSky(final BlockPos pos) {
        return this.getBrightness(LightType.SKY, this.globalPos) >= this.getMaxLightLevel();
    }

    @Override
    public int getBlockTint(final BlockPos pos, final ColorResolver colorResolver) {
        return this.level.getBlockTint(pos, colorResolver);
    }

    @Override
    public @Nullable TileEntity getBlockEntity(final BlockPos pos) {
        return this.level.getBlockEntity(pos);
    }

    @Override
    public @NotNull BlockState getBlockState(final BlockPos pos) {
        if (pos.equals(this.localPos)) {
            return this.state;
        }

        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public @NotNull FluidState getFluidState(final BlockPos pos) {
        if (pos.equals(this.localPos)) {
            return this.state.getFluidState();
        }

        return Fluids.EMPTY.defaultFluidState();
    }

    // 1.16.5: IBlockDisplayReader doesn't declare getHeight(); keep as utility method
    public int getHeight() {
        return this.level.getHeight();
    }

    // 1.16.5: getMinBuildHeight() doesn't exist; min height is always 0
    public int getMinBuildHeight() {
        return 0;
    }

    public ClientWorld getLevel() {
        return this.level;
    }
}
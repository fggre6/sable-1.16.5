package dev.ryanhcode.sable.mixin.particle;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.profiler.IProfiler;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.storage.ISpawnWorldInfo;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;
import java.util.function.Supplier;

/**
 * Adds animate ticks for blocks on sub-levels.
 */
@Mixin(ClientWorld.class)
public abstract class ClientLevelMixin extends World {

    protected ClientLevelMixin(final ISpawnWorldInfo worldData, final RegistryKey<World> dimension, final DimensionType dimensionType, final Supplier<IProfiler> profiler, final boolean isClientSide, final boolean isDebug, final long seed) {
        super(worldData, dimension, dimensionType, profiler, isClientSide, isDebug, seed);
    }

    @Shadow(aliases = {"func_184153_a"})
    public abstract void doAnimateTick(int i, int j, int k, int l, Random randomSource, boolean bl, BlockPos.Mutable mutableBlockPos);

    @Inject(method = "animateTick", at = @At("TAIL"))
    public void sable$subLevelAnimateTick(final int x, final int y, final int z, final CallbackInfo ci,
                                          @Local final Random randomSource, @Local final BlockPos.Mutable pos) {
        final Iterable<SubLevel> intersectingSubLevels = Sable.HELPER.getAllIntersecting(this, new BoundingBox3d(x - 32, y - 32, z - 32, x + 32, y + 32, z + 32));

        final BoundingBox3i tickingBounds = new BoundingBox3i();
        final BoundingBox3i clippedBounds = new BoundingBox3i();
        final Vector3d playerPos = new Vector3d();

        for (final SubLevel subLevel : intersectingSubLevels) {
            final Vector3d position = subLevel.logicalPose().transformPositionInverse(playerPos.set(x, y, z));
            final int centerX = MathHelper.floor(position.x);
            final int centerY = MathHelper.floor(position.y);
            final int centerZ = MathHelper.floor(position.z);
            tickingBounds.set(centerX - 16, centerY - 16, centerZ - 16, centerX + 16, centerY + 16, centerZ + 16);
            tickingBounds.intersect(subLevel.getPlot().getBoundingBox(), clippedBounds);

            final int volume = clippedBounds.volume();
            if (volume <= 0) {
                continue;
            }

            // The extra random float at the end adds random variance to the selection, so tiny sub-levels are also ticked
            final int randomCount = MathHelper.floor(667.0F * volume / (32 * 32 * 32) + randomSource.nextFloat());
            final int spanX = clippedBounds.maxX - clippedBounds.minX + 1;
            final int spanY = clippedBounds.maxY - clippedBounds.minY + 1;
            final int spanZ = clippedBounds.maxZ - clippedBounds.minZ + 1;
            if (spanX <= 0 || spanY <= 0 || spanZ <= 0) {
                continue;
            }

            for (int i = 0; i < randomCount; i++) {
                final int randomX = clippedBounds.minX + randomSource.nextInt(spanX);
                final int randomY = clippedBounds.minY + randomSource.nextInt(spanY);
                final int randomZ = clippedBounds.minZ + randomSource.nextInt(spanZ);
                this.doAnimateTick(randomX, randomY, randomZ, 1, randomSource, false, pos);
            }
        }
    }
}

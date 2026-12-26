package dev.ryanhcode.sable.mixin.particle;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

/**
 * Adds animate ticks for blocks on sub-levels.
 */
@Mixin(ClientWorld.class)
public abstract class ClientLevelMixin extends World {

    @Shadow
    public abstract void doAnimateTick(int i, int j, int k, int l, Random randomSource, @Nullable Block block, BlockPos.Mutable mutableBlockPos);

    @Inject(method = "animateTick", at = @At("TAIL"))
    public void sable$subLevelAnimateTick(final int x, final int y, final int z, final CallbackInfo ci, @Local final Random randomSource, @Local final Block block, @Local final BlockPos.Mutable pos) {
        final Iterable<SubLevel> intersectingSubLevels = Sable.HELPER.getAllIntersecting(this, new BoundingBox3d(x - 32, y - 32, z - 32, x + 32, y + 32, z + 32));

        final BoundingBox3i tickingBounds = new BoundingBox3i();
        final Vector3d playerPos = new Vector3d();

        for (final SubLevel subLevel : intersectingSubLevels) {
            final Vector3d position = subLevel.logicalPose().transformPositionInverse(playerPos.set(x, y, z));
            tickingBounds.set(
                    MathHelper.floor(position.x),
                    MathHelper.floor(position.y),
                    MathHelper.floor(position.z),
                    MathHelper.floor(position.x),
                    MathHelper.floor(position.y),
                    MathHelper.floor(position.z));
            tickingBounds.expand(16, 16, 16);
            tickingBounds.intersect(subLevel.getPlot().getBoundingBox());

            // The extra random float at the end adds random variance to the selection, so tiny sub-levels are also ticked
            final int randomCount = MathHelper.floor(667.0F * tickingBounds.volume() / (32 * 32 * 32) + randomSource.nextFloat());
            for (int i = 0; i < randomCount; i++) {
                final int randomX = tickingBounds.minX + randomSource.nextInt(tickingBounds.maxX - tickingBounds.minX + 1);
                final int randomY = tickingBounds.minY + randomSource.nextInt(tickingBounds.maxY - tickingBounds.minY + 1);
                final int randomZ = tickingBounds.minZ + randomSource.nextInt(tickingBounds.maxZ - tickingBounds.minZ + 1);
                this.doAnimateTick(randomX, randomY, randomZ, 1, randomSource, block, pos);
            }
        }
    }
}

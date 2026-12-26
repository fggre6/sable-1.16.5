package dev.ryanhcode.sable.mixin.stop_rain;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.LevelAccelerator;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.World;
import net.minecraft.world.gen.Heightmap;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorldRenderer.class)
public class LevelRenderMixin {

    @Unique
    private static int sable$getSubLevelHeight(final World level, final int pX, final int yOffset, final int pZ) {
        final LevelAccelerator accelerator = new LevelAccelerator(level);

        final BlockPos.Mutable mutableBlockPos = new BlockPos.Mutable();
        final Vector3d checkingPos = new Vector3d();
        final Vector3d localUp = new Vector3d(0, 1, 0);

        // 1.16.5: World has no no-arg getHeight(); DimensionType#logicalHeight() gives the world height.
        final BoundingBox3dc minMaxBB = new BoundingBox3d(pX, 0, pZ, pX + 1, level.dimensionType().logicalHeight(), pZ + 1);
        int maxHeight = Integer.MIN_VALUE;
        for (final SubLevel subLevel : Sable.HELPER.getAllIntersecting(level, minMaxBB)) {
            subLevel.logicalPose().transformPositionInverse(checkingPos.set(pX + 0.5f, subLevel.boundingBox().maxY(), pZ + 0.5f));
            subLevel.logicalPose().transformNormalInverse(localUp.set(0, 1, 0));

            final double checkingDistance = subLevel.boundingBox().maxY() - subLevel.boundingBox().minY();
            for (int i = 0; i < checkingDistance; i++) {
                checkingPos.sub(localUp);

                final BlockState gatheredState = accelerator.getBlockState(mutableBlockPos.set(checkingPos.x, checkingPos.y, checkingPos.z));
                if (gatheredState.getMaterial().blocksMotion() || !gatheredState.getFluidState().isEmpty()) {
                    subLevel.logicalPose().transformPosition(checkingPos);
                    maxHeight = (int) Math.max(maxHeight, checkingPos.y + yOffset);
                    break;
                }
            }
        }

        return maxHeight;
    }

    // 1.16.5 WorldRenderer#renderSnowAndRain calls World#getHeightmapPos(Heightmap.Type, BlockPos),
    // not World#getHeight(Heightmap.Type, int, int) (single invocation at bytecode offset 302).
    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getHeightmapPos(Lnet/minecraft/world/gen/Heightmap$Type;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/BlockPos;"))
    public BlockPos sable$preventRainThoughSubLevel(final World instance, final Heightmap.Type types, final BlockPos blockPos, final Operation<BlockPos> original) {
        final BlockPos pos = original.call(instance, types, blockPos);
        final int height = Math.max(pos.getY(), sable$getSubLevelHeight(instance, pos.getX(), 1, pos.getZ()));
        return new BlockPos(pos.getX(), height, pos.getZ());
    }

    // 1.16.5 WorldRenderer#tickRain calls IWorldReader#getHeightmapPos twice:
    // ordinal 0 = rain splash particle height (offset 189), ordinal 1 = rain sound height check (offset 521).
    // Only ordinal 0 should be raised, so the sound check keeps its vanilla semantics.
    @WrapOperation(method = "tickRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/IWorldReader;getHeightmapPos(Lnet/minecraft/world/gen/Heightmap$Type;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/BlockPos;", ordinal = 0))
    public BlockPos sable$stopSplashParticles(final IWorldReader instance, final Heightmap.Type types, final BlockPos blockPos, final Operation<BlockPos> original) {
        int height = original.call(instance, types, blockPos).getY();
        if (instance instanceof World) {
            final World level = (World) instance;
            height = Math.max(height, sable$getSubLevelHeight(level, blockPos.getX(), 2, blockPos.getZ()));
        }

        return new BlockPos(blockPos.getX(), height, blockPos.getZ());
    }
}

package dev.ryanhcode.sable.mixin.prevent_freezing;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Biome.class)
public class BiomeMixin {

    @WrapMethod(method = "shouldFreeze(Lnet/minecraft/world/IWorldReader;Lnet/minecraft/util/math/BlockPos;Z)Z")
    public boolean sable$preventFreezing(final IWorldReader levelReader, final BlockPos blockPos, final boolean bl, final Operation<Boolean> original) {
        if (!original.call(levelReader, blockPos, bl)) {
            return false;
        }

        if (levelReader instanceof World) {
            final World level = (World) levelReader;
            final SableCompanion helper = Sable.HELPER;
            final SubLevelAccess parent = helper.getContaining(level, blockPos);
            BlockPos projectedPos = blockPos;
            if (parent != null) {
                org.joml.Vector3d transformed = parent.logicalPose().transformPosition(
                        new org.joml.Vector3d(projectedPos.getX() + 0.5, projectedPos.getY() + 0.5, projectedPos.getZ() + 0.5));
                projectedPos = new BlockPos(transformed.x, transformed.y, transformed.z);
            }
            final BoundingBox3d bb3d = new BoundingBox3d(projectedPos);

            final Iterable<SubLevel> allIntersecting = helper.getAllIntersecting(level, bb3d);
            for (final SubLevel subLevel : allIntersecting) {
                if (subLevel == parent) {
                    continue;
                }

                bb3d.set(projectedPos.getX(), projectedPos.getY(), projectedPos.getZ(), projectedPos.getX() + 1, projectedPos.getY() + 1, projectedPos.getZ() + 1);
                bb3d.transformInverse(subLevel.logicalPose());
                // 1.16.5 official mappings: betweenClosed returns Iterable<BlockPos>
                Iterable<BlockPos> blocks = BlockPos.betweenClosed(
                        new BlockPos(MathHelper.floor(bb3d.minX()), MathHelper.floor(bb3d.minY()), MathHelper.floor(bb3d.minZ())),
                        new BlockPos(MathHelper.floor(bb3d.maxX()), MathHelper.floor(bb3d.maxY()), MathHelper.floor(bb3d.maxZ())));
                for (BlockPos p : blocks) {
                    if (!level.getBlockState(p).getMaterial().isReplaceable()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }
}

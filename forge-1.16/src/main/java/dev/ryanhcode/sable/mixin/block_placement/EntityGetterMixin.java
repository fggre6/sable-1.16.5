package dev.ryanhcode.sable.mixin.block_placement;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.IEntityReader;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.IBooleanFunction;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

/**
 * Disallows placing blocks on sub-levels inside of entities
 */
@Mixin(IEntityReader.class)
public interface EntityGetterMixin {

    @Shadow
    List<Entity> getEntities(@org.jetbrains.annotations.Nullable Entity pEntity, AxisAlignedBB pArea);

    @Shadow(aliases = {"func_217369_A"})
    List<? extends PlayerEntity> players();

    /**
     * @author RyanH
     * @reason Taking sub-levels into account
     */
    @Overwrite(aliases = {"func_195585_a"})
    default boolean isUnobstructed(@Nullable final Entity pEntity, final VoxelShape voxelShape) {
        if (voxelShape.isEmpty()) {
            return true;
        } else {
            for (final Entity entity : this.getEntities(pEntity, voxelShape.bounds())) {
                final AxisAlignedBB entityBounds = entity.getBoundingBox();

                boolean fine = VoxelShapes.joinIsNotEmpty(voxelShape, VoxelShapes.create(entityBounds), IBooleanFunction.AND);

                final BoundingBox3d queryBounds = new BoundingBox3d(entityBounds);
                queryBounds.expand(1.5, queryBounds);
                final Iterable<SubLevel> intersecting = Sable.HELPER.getAllIntersecting(entity.level, queryBounds);

                for (final SubLevel subLevel : intersecting) {
                    if (fine) continue;

                    final BoundingBox3d bb = new BoundingBox3d(entityBounds);
                    bb.transformInverse(subLevel.logicalPose(), bb);
                    bb.expand(-0.75 / 16.0, bb);
                    if (VoxelShapes.joinIsNotEmpty(voxelShape, VoxelShapes.create(new AxisAlignedBB(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())), IBooleanFunction.AND))
                        fine = true;
                }

                if (!entity.removed && entity.blocksBuilding && (
                        pEntity == null || !entity.isPassengerOfSameVehicle(pEntity)
                ) && fine) {
                    return false;
                }
            }

            return true;
        }
    }

}
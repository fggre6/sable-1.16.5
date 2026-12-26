package dev.ryanhcode.sable.mixinhelpers;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.voxel_shape_iteration.FastVoxelShapeIterable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import org.joml.Vector3d;

import java.util.Iterator;

/**
 * Checks whether an entity AABB intersects any sub-level voxel collision box.
 * <p>
 * 1.16.5 port: the upstream implementation relies on OrientedBoundingBox3d + SAT
 * and LevelReusedVectors, neither of which exists in this port. Instead every
 * voxel collision box is transformed with the sub-level {@link Pose3dc} into
 * world space and its axis-aligned bounding hull is tested against the entity
 * AABB. Callers only distinguish {@code null} (no collision) from non-null
 * (collision), so an approximate MTV along the smallest overlap axis is returned.
 */
public class CanFallAtleastHelper {

    private static final double ENTITY_INSET = 0.05;
    private static final double CONSIDERATION_EXPAND = 1.05;
    private static final double FENCE_EXTRA_DOWN = 1.0;

    public static Vector3d canFallAtleastWithSubLevels(final World level, final AxisAlignedBB aabb) {
        // Expand by 1.05 to include nearby sub-levels (fences).
        final BoundingBox3d considerationBounds = new BoundingBox3d(aabb).expand(CONSIDERATION_EXPAND);
        final Iterable<SubLevel> intersecting = Sable.HELPER.getAllIntersecting(level, considerationBounds);

        // Upstream shrinks the entity OBB by 0.1 on X and Z (0.05 per side), Y unchanged.
        final AxisAlignedBB entityBounds = new AxisAlignedBB(
                aabb.minX + ENTITY_INSET, aabb.minY, aabb.minZ + ENTITY_INSET,
                aabb.maxX - ENTITY_INSET, aabb.maxY, aabb.maxZ - ENTITY_INSET);
        final double entityCenterX = (entityBounds.minX + entityBounds.maxX) * 0.5;
        final double entityCenterY = (entityBounds.minY + entityBounds.maxY) * 0.5;
        final double entityCenterZ = (entityBounds.minZ + entityBounds.maxZ) * 0.5;

        final BoundingBox3d localBounds = new BoundingBox3d();
        final Vector3d corner = new Vector3d();
        final IBlockReader blockReader = level;

        for (final SubLevel subLevel : intersecting) {
            final Pose3dc pose = subLevel.lastPose();

            // Transform the entity AABB into sub-level local space (X/Z inset,
            // one extra block downward for fences).
            localBounds.set(aabb);
            localBounds.minX += ENTITY_INSET;
            localBounds.maxX -= ENTITY_INSET;
            localBounds.minZ += ENTITY_INSET;
            localBounds.maxZ -= ENTITY_INSET;
            localBounds.transformInverse(pose, localBounds);
            localBounds.minY -= FENCE_EXTRA_DOWN;

            final Iterable<BlockPos> blocks = BlockPos.betweenClosed(
                    new BlockPos(localBounds.minX, localBounds.minY - 1.0, localBounds.minZ),
                    new BlockPos(localBounds.maxX, localBounds.maxY, localBounds.maxZ));

            for (final BlockPos block : blocks) {
                final BlockState state = level.getBlockState(block);
                if (state.isAir()) {
                    continue;
                }

                final VoxelShape voxelShape = state.getCollisionShape(blockReader, block);
                final Iterator<BoundingBox3dc> iterator = ((FastVoxelShapeIterable) voxelShape).sable$allBoxes();

                while (iterator.hasNext()) {
                    final BoundingBox3dc box = iterator.next();

                    // World-space AABB hull of the transformed voxel collision box.
                    final double minX = box.minX() + block.getX();
                    final double minY = box.minY() + block.getY();
                    final double minZ = box.minZ() + block.getZ();
                    final double maxX = box.maxX() + block.getX();
                    final double maxY = box.maxY() + block.getY();
                    final double maxZ = box.maxZ() + block.getZ();

                    double hullMinX = Double.POSITIVE_INFINITY;
                    double hullMinY = Double.POSITIVE_INFINITY;
                    double hullMinZ = Double.POSITIVE_INFINITY;
                    double hullMaxX = Double.NEGATIVE_INFINITY;
                    double hullMaxY = Double.NEGATIVE_INFINITY;
                    double hullMaxZ = Double.NEGATIVE_INFINITY;

                    for (int i = 0; i < 8; i++) {
                        corner.set(
                                (i & 1) == 0 ? minX : maxX,
                                (i & 2) == 0 ? minY : maxY,
                                (i & 4) == 0 ? minZ : maxZ);
                        pose.transformPosition(corner, corner);
                        hullMinX = Math.min(hullMinX, corner.x);
                        hullMinY = Math.min(hullMinY, corner.y);
                        hullMinZ = Math.min(hullMinZ, corner.z);
                        hullMaxX = Math.max(hullMaxX, corner.x);
                        hullMaxY = Math.max(hullMaxY, corner.y);
                        hullMaxZ = Math.max(hullMaxZ, corner.z);
                    }

                    final double overlapX = Math.min(entityBounds.maxX, hullMaxX) - Math.max(entityBounds.minX, hullMinX);
                    if (overlapX <= 0.0) continue;
                    final double overlapY = Math.min(entityBounds.maxY, hullMaxY) - Math.max(entityBounds.minY, hullMinY);
                    if (overlapY <= 0.0) continue;
                    final double overlapZ = Math.min(entityBounds.maxZ, hullMaxZ) - Math.max(entityBounds.minZ, hullMinZ);
                    if (overlapZ <= 0.0) continue;

                    // Approximate MTV along the axis of minimum overlap.
                    final Vector3d mtv = new Vector3d();
                    if (overlapX <= overlapY && overlapX <= overlapZ) {
                        mtv.x = entityCenterX < (hullMinX + hullMaxX) * 0.5 ? -overlapX : overlapX;
                    } else if (overlapY <= overlapZ) {
                        mtv.y = entityCenterY < (hullMinY + hullMaxY) * 0.5 ? -overlapY : overlapY;
                    } else {
                        mtv.z = entityCenterZ < (hullMinZ + hullMaxZ) * 0.5 ? -overlapZ : overlapZ;
                    }
                    return mtv;
                }
            }
        }

        return null;
    }
}

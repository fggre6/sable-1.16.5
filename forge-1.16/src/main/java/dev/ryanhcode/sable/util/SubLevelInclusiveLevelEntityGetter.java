package dev.ryanhcode.sable.util;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.16.5 safe degradation of the upstream {@code LevelEntityGetter} wrapper.
 * 1.16.5 has no {@code LevelEntityGetter}, {@code EntityAccess}, {@code EntityTypeTest}
 * or {@code AbortableIterationConsumer} (introduced in 1.17+), so direct entity-storage
 * interception is not portable. This class instead exposes the sub-level-aware bounding
 * box transforms that a 1.16.5 {@code World#getEntities} caller needs.
 */
public class SubLevelInclusiveLevelEntityGetter {

    public static final int MAX_GET_SIDE_LENGTH = 100_000;

    private final World level;

    public SubLevelInclusiveLevelEntityGetter(final World level) {
        this.level = level;
    }

    public World getLevel() {
        return this.level;
    }

    /**
     * Returns the world-space AABBs that should be queried for entities intersecting the given
     * AABB, taking the containing sub-level and intersecting sub-levels into account.
     */
    public List<AxisAlignedBB> collectSearchBounds(final AxisAlignedBB aabb) {
        if (aabb.getSize() > MAX_GET_SIDE_LENGTH) {
            Sable.LOGGER.error("Aborting entity get for abnormally large AxisAlignedBB: {}", aabb);
            return new ArrayList<>();
        }

        final List<AxisAlignedBB> bounds = new ArrayList<>();
        bounds.add(aabb);

        final SubLevelAccess containing = Sable.HELPER.getContaining(this.level, aabb.getCenter());
        final BoundingBox3d bb = new BoundingBox3d(aabb);
        if (containing != null) {
            bounds.add(bb.transform(containing.logicalPose(), new BoundingBox3d(bb)).toAABB());
        }

        final Iterable<SubLevel> intersecting = Sable.HELPER.getAllIntersecting(this.level, new BoundingBox3d(bb));
        for (final SubLevel otherSubLevel : intersecting) {
            if (otherSubLevel == containing) {
                continue;
            }
            bounds.add(new BoundingBox3d(bb).transformInverse(otherSubLevel.logicalPose(), new BoundingBox3d()).toAABB());
        }

        return bounds;
    }
}

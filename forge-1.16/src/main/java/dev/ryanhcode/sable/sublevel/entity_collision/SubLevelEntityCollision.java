package dev.ryanhcode.sable.sublevel.entity_collision;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.math.LevelReusedVectors;
import dev.ryanhcode.sable.companion.math.*;
import dev.ryanhcode.sable.mixinterface.EntityExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.LevelAccelerator;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Handles collision between an {@link Entity} and {@link SubLevel SubLevels}
 */
public class SubLevelEntityCollision {

    /**
     * Handles collision between an {@link Entity} and {@link SubLevel SubLevels}
     * <p>
     * Simplified version for 1.16.5 compatibility
     *
     * @param entity             The entity to collide
     * @param collisionMotionMoj The motion of the entity
     * @return The new motion of the entity after collision
     */
    public static CollisionInfo collide(final Entity entity, final Vector3d collisionMotionMoj, final Vector3d velocityMotionMoj, final LevelReusedVectors sink) {
        final CollisionInfo collisionInfo = new CollisionInfo();
        collisionInfo.motion = collisionMotionMoj.add(velocityMotionMoj);
        return collisionInfo;
    }

    public static double getHitBoxYaw(final Pose3dc subLevelPose) {
        return 0.0;
    }

    private static @NotNull VoxelShape getSubLevelEntityCollisionShape(final Entity entity,
                                                                       final org.joml.Vector3dc boundsCenter,
                                                                       final Pose3dc subLevelPose,
                                                                       final BlockState state,
                                                                       final LevelAccelerator level,
                                                                       final BlockPos pos,
                                                                       final LevelReusedVectors sink) {
        return state.getCollisionShape(level, pos);
    }

    private static boolean tryStepUp(final Entity entity,
                                     final LevelAccelerator accel,
                                     final LevelReusedVectors sink,
                                     final Pose3dc subLevelPose,
                                     final Iterable<BlockPos> blocks,
                                     final org.joml.Vector3dc entityBoundsCenter,
                                     final AxisAlignedBB entityBounds,
                                     final Object entityBoundsOBB,
                                     final Object cubeOBB,
                                     final org.joml.Vector3dc maxMTV,
                                     final org.joml.Vector3dc normalizedMTV,
                                     final Vector3d collisionMotion) {
        return false;
    }

    private static boolean hasCollision(final LevelAccelerator accel, final LevelReusedVectors sink, final Pose3dc subLevelPose, final Iterable<BlockPos> blocks, final Object entityBoundsOBB, final Object cubeOBB, final org.joml.Vector3d boundsCenter) {
        return false;
    }

    /**
     * The first collision with a sub-level during a collision check
     */
    public static class FirstCollisionInfo {
        private final org.joml.Vector3dc localLocation;
        private final org.joml.Vector3dc globalDirection;
        private final boolean horizontal;
        private final boolean bouncy;
        private final BlockState block;

        public FirstCollisionInfo(org.joml.Vector3dc localLocation, org.joml.Vector3dc globalDirection, boolean horizontal, boolean bouncy, BlockState block) {
            this.localLocation = localLocation;
            this.globalDirection = globalDirection;
            this.horizontal = horizontal;
            this.bouncy = bouncy;
            this.block = block;
        }

        public org.joml.Vector3dc localLocation() { return this.localLocation; }

        public org.joml.Vector3dc globalDirection() { return this.globalDirection; }

        public boolean horizontal() { return this.horizontal; }

        public boolean bouncy() { return this.bouncy; }

        public BlockState block() { return this.block; }
    }

    public static class CollisionInfo {
        public SubLevel preTrackingSubLevel;
        public Vector3d preDeltaMovement;

        public boolean subLevelHorizontalCollision;
        public boolean horizontalCollision;
        public boolean verticalCollision;
        public boolean verticalCollisionBelow;
        public boolean minorHorizontalCollision;
        public Vector3d inheritedMotion;
        public Vector3d motion;
        public SubLevel trackingSubLevel;
        public Map<SubLevel, FirstCollisionInfo> firstCollisions;
    }

}

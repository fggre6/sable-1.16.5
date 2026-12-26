package dev.ryanhcode.sable.sublevel.tracking_points;

import dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.UUID;

/**
 * @param globalPlaceholderPosition we store a global placeholder for tracking points that are made before a sub-level is
 *                                  saved, that is removed when it is moved & saved in the holding chunk map
 */
public class TrackingPoint {
    private final boolean inSubLevel;
    private final UUID subLevelID;
    private final GlobalSavedSubLevelPointer lastSavedSubLevelPointer;
    private final Vector3d point;
    private final Vector3d globalPlaceholderPosition;

    public TrackingPoint(boolean inSubLevel, @Nullable UUID subLevelID, @Nullable GlobalSavedSubLevelPointer lastSavedSubLevelPointer, Vector3d point, Vector3d globalPlaceholderPosition) {
        this.inSubLevel = inSubLevel;
        this.subLevelID = subLevelID;
        this.lastSavedSubLevelPointer = lastSavedSubLevelPointer;
        this.point = point;
        this.globalPlaceholderPosition = globalPlaceholderPosition;
    }

    public boolean inSubLevel() { return this.inSubLevel; }

    public UUID subLevelID() { return this.subLevelID; }

    public GlobalSavedSubLevelPointer lastSavedSubLevelPointer() { return this.lastSavedSubLevelPointer; }

    public Vector3d point() { return this.point; }

    public Vector3d globalPlaceholderPosition() { return this.globalPlaceholderPosition; }

}
package dev.ryanhcode.sable.sublevel.tracking_points;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer;
import dev.ryanhcode.sable.util.SableNBTUtils;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.storage.WorldSavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3dc;

import java.util.Map;
import java.util.UUID;

/**
 * Stores tracking points for entities/players in sub-levels
 *
 * 1.16.5 adaptation:
 * - WorldSavedData uses different API (no HolderLookup.Provider)
 * - No NbtOps, use simple read/write methods on GlobalSavedSubLevelPointer
 * - Simplified: removed holding chunk map dependencies for now
 */
public class SubLevelTrackingPointSavedData extends WorldSavedData {
    public static final String FILE_ID = "sable_tracking_points";
    private final ServerWorld level;
    private final Map<UUID, TrackingPoint> trackingPoints = new Object2ObjectOpenHashMap<>();

    public SubLevelTrackingPointSavedData(final ServerWorld level) {
        super(FILE_ID);
        this.level = level;
    }

    public SubLevelTrackingPointSavedData(final String name, final ServerWorld level) {
        super(name);
        this.level = level;
    }

    public static SubLevelTrackingPointSavedData getOrLoad(final ServerWorld level) {
        return level.getDataStorage().computeIfAbsent(
                () -> new SubLevelTrackingPointSavedData(level),
                FILE_ID);
    }

    @Override
    public void load(final CompoundNBT tag) {
        final CompoundNBT trackingPointsTag = tag.getCompound("tracking_points");

        for (final String key : trackingPointsTag.getAllKeys()) {
            final UUID uuid = UUID.fromString(key);
            final CompoundNBT pointTag = trackingPointsTag.getCompound(key);

            final boolean inSubLevel = pointTag.getBoolean("InSubLevel");
            final GlobalSavedSubLevelPointer pointer = pointTag.contains("SubLevelPointer") ?
                    GlobalSavedSubLevelPointer.read(pointTag.getCompound("SubLevelPointer")) :
                    null;
            final org.joml.Vector3d point = SableNBTUtils.readVector3d(pointTag.getCompound("Point"));

            org.joml.Vector3d globalPlaceholder = null;

            if (pointTag.contains("GlobalPlaceholder")) {
                globalPlaceholder = SableNBTUtils.readVector3d(pointTag.getCompound("GlobalPlaceholder"));
            }

            UUID subLevelID = null;

            if (pointTag.contains("SubLevelID")) {
                subLevelID = pointTag.getUUID("SubLevelID");
            }

            final TrackingPoint trackingPoint = new TrackingPoint(inSubLevel, subLevelID, pointer, point, globalPlaceholder);
            this.trackingPoints.put(uuid, trackingPoint);
        }
    }

    @Override
    public @NotNull CompoundNBT save(final CompoundNBT compoundTag) {
        final CompoundNBT loginPointsTag = new CompoundNBT();

        for (final Map.Entry<UUID, TrackingPoint> entry : this.trackingPoints.entrySet()) {
            final CompoundNBT pointTag = new CompoundNBT();

            final TrackingPoint trackingPoint = entry.getValue();
            pointTag.putBoolean("InSubLevel", trackingPoint.inSubLevel());
            if (trackingPoint.lastSavedSubLevelPointer() != null) {
                pointTag.put("SubLevelPointer", trackingPoint.lastSavedSubLevelPointer().write());
            }
            pointTag.put("Point", SableNBTUtils.writeVector3d(trackingPoint.point()));

            if (trackingPoint.globalPlaceholderPosition() != null) {
                pointTag.put("GlobalPlaceholder", SableNBTUtils.writeVector3d(trackingPoint.globalPlaceholderPosition()));
            }

            if (trackingPoint.subLevelID() != null) {
                pointTag.putUUID("SubLevelID", trackingPoint.subLevelID());
            }

            loginPointsTag.put(entry.getKey().toString(), pointTag);
        }

        compoundTag.put("tracking_points", loginPointsTag);

        return compoundTag;
    }

    /**
     * Generates a tracking point for a player to spawn at
     */
    public @Nullable UUID generateTrackingPoint(final ServerPlayerEntity player) {
        final ServerSubLevel subLevel = (ServerSubLevel) Sable.HELPER.getTrackingSubLevel(player);

        return this.generateTrackingPoint(player, subLevel);
    }

    /**
     * Generates a tracking point for a player
     */
    public @Nullable UUID generateTrackingPoint(final ServerPlayerEntity player, final ServerSubLevel subLevel) {
        if (subLevel == null) return null;

        final GlobalSavedSubLevelPointer pointer = subLevel.getLastSerializationPointer();
        final org.joml.Vector3d globalPlaceholderPosition = pointer == null ? JOMLConversion.toJOML(player.position()) : null;
        final TrackingPoint trackingPoint = new TrackingPoint(true, subLevel.getUniqueId(), pointer, subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(player.position())), globalPlaceholderPosition);
        final UUID uuid = player.getUUID();

        this.trackingPoints.put(uuid, trackingPoint);
        this.setDirty();

        return uuid;
    }

    /**
     * Generates a tracking point for a position
     */
    public @Nullable UUID generateTrackingPoint(final org.joml.Vector3d pos, final ServerSubLevel subLevel) {
        if (subLevel == null) return null;

        final GlobalSavedSubLevelPointer pointer = subLevel.getLastSerializationPointer();
        final org.joml.Vector3d globalPlaceholderPosition = pointer == null ? new org.joml.Vector3d(pos) : null;
        final TrackingPoint trackingPoint = new TrackingPoint(true, subLevel.getUniqueId(), pointer, new org.joml.Vector3d(pos), globalPlaceholderPosition);
        final UUID uuid = UUID.randomUUID();

        this.trackingPoints.put(uuid, trackingPoint);
        this.setDirty();

        return uuid;
    }

    public class TakenLoginPoint {
        private final Vector3dc position;
        private final UUID subLevelId;
        private final org.joml.Vector3d localAnchor;

        public TakenLoginPoint(Vector3dc position, @Nullable UUID subLevelId, @Nullable org.joml.Vector3d localAnchor) {
            this.position = position;
            this.subLevelId = subLevelId;
            this.localAnchor = localAnchor;
        }

        public Vector3dc position() { return this.position; }

        public UUID subLevelId() { return this.subLevelId; }

        public org.joml.Vector3d localAnchor() { return this.localAnchor; }
    }

    public TakenLoginPoint take(final UUID uuid, final boolean remove) {
        final TrackingPoint point = remove ? this.trackingPoints.remove(uuid) : this.trackingPoints.get(uuid);

        if (remove) {
            this.setDirty();
        }

        if (point == null) {
            return null;
        }

        if (point.inSubLevel()) {
            final SubLevel existingSubLevel = (SubLevel) Sable.HELPER.getContaining(this.level, point.point());

            if (existingSubLevel != null) {
                return new TakenLoginPoint(existingSubLevel.logicalPose().transformPosition(new org.joml.Vector3d(point.point())), existingSubLevel.getUniqueId(), new org.joml.Vector3d(point.point()));
            } else {
                final GlobalSavedSubLevelPointer pointer = point.lastSavedSubLevelPointer();

                if (pointer != null) {
                    Sable.LOGGER.warn("Player logged in with tracking point in non-loaded sub-level but holding chunk map not available. Placing at global placeholder.");
                }

                final org.joml.Vector3d placeholder = point.globalPlaceholderPosition();

                if (placeholder != null) {
                    return new TakenLoginPoint(placeholder, null, null);
                } else {
                    Sable.LOGGER.error("Player logged in with tracking point in non-loaded sub-level without a placeholder.");
                    return null;
                }
            }
        }

        return new TakenLoginPoint(point.point(), null, null);
    }

    public Iterable<Map.Entry<UUID, TrackingPoint>> getAllTrackingPoints() {
        return new ObjectArrayList<>(this.trackingPoints.entrySet());
    }

    public void setTrackingPoint(final UUID key, final TrackingPoint point) {
        this.trackingPoints.put(key, point);
        this.setDirty();
    }

    public void removeTrackingPoint(final UUID key) {
        this.trackingPoints.remove(key);
        this.setDirty();
    }

    @Nullable
    public TrackingPoint getTrackingPoint(final UUID uuid) {
        return this.trackingPoints.get(uuid);
    }
}

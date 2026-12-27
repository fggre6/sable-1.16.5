package dev.ryanhcode.sable.sublevel;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.*;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4d;

import java.util.UUID;

/**
 * A sub-level is a subdivision of a level.
 */
public abstract class SubLevel implements SubLevelAccess {

    private final World level;

    private final int plotX;

    private final int plotY;

    private final Pose3d pose;

    protected final Pose3d lastPose;

    protected final BoundingBox3d globalBounds = new BoundingBox3d(0, 0, 0, 0, 0, 0);

    protected final BoundingBox3d lastGlobalBounds = new BoundingBox3d(0, 0, 0, 0, 0, 0);

    private final Matrix4d globalBoundsTransform = new Matrix4d();

    private boolean isRemoved = false;

    private UUID uniqueId = null;

    @Nullable
    private String name = null;

    private final LevelPlot plot;

    protected SubLevel(final World level, final int plotX, final int plotY, final Pose3d pose) {
        this.level = level;
        this.plotX = plotX;
        this.plotY = plotY;
        this.pose = new Pose3d(pose);
        this.lastPose = new Pose3d(pose);

        // 1.16.5: create the plot in the constructor like 1.21 so callers (e.g.
        // ServerSubLevelContainer.createSubLevel's setBiome) never observe a null plot.
        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            throw new IllegalStateException("Level does not have a plot container: " + level);
        }
        this.plot = this.createPlot(container, this.plotX, this.plotY, container.getLogPlotSize());
    }

    public void initializePlot(final SubLevelContainer container, final int logPlotSize) {
        // Plot is already created in the constructor; kept for API compatibility.
    }

    protected abstract LevelPlot createPlot(final SubLevelContainer plotContainer, final int plotX, final int plotY, final int logPlotSize);

    public void updateLastPose() {
        this.lastPose.set(this.pose);
    }

    public void tick() {
        if (this.plot != null) {
            this.plot.tick();
        }
    }

    public void updateBoundingBox() {
        final dev.ryanhcode.sable.companion.math.BoundingBox3ic plotBounds = this.plot.getBoundingBox();
        this.lastGlobalBounds.set(this.globalBounds);
        this.globalBounds.set(plotBounds.minX(), plotBounds.minY(), plotBounds.minZ(),
                plotBounds.maxX() + 1.0, plotBounds.maxY() + 1.0, plotBounds.maxZ() + 1.0);
        this.globalBounds.transform(this.pose);
    }

    @ApiStatus.Internal
    public void onPlotBoundsChanged() {
    }

    @ApiStatus.Internal
    public void forceUpdateGlobalBounds() {
        this.lastGlobalBounds.set(this.globalBounds);
    }

    public World getLevel() {
        return this.level;
    }

    public int getPlotX() {
        return this.plotX;
    }

    public int getPlotY() {
        return this.plotY;
    }

    @Override
    public Pose3d logicalPose() {
        return this.pose;
    }

    @Override
    public Pose3dc lastPose() {
        return this.lastPose;
    }

    @Override
    public BoundingBox3dc boundingBox() {
        return this.globalBounds;
    }

    public LevelPlot getPlot() {
        return this.plot;
    }

    @ApiStatus.Internal
    public void onRemove() {
        if (this.plot != null) {
            this.plot.onRemove();
        }
        this.markRemoved();
    }

    public boolean isRemoved() {
        return this.isRemoved;
    }

    public void markRemoved() {
        this.isRemoved = true;
    }

    @ApiStatus.Internal
    public void setUniqueId(final UUID uniqueId) {
        this.uniqueId = uniqueId;
    }

    @Override
    public @NotNull UUID getUniqueId() {
        return this.uniqueId;
    }

    @Override
    public @Nullable String getName() {
        return this.name;
    }

    public void setName(@Nullable final String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return "[name=" + this.name + ", id=" + this.uniqueId + "]";
    }
}

package dev.ryanhcode.sable.sublevel;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.network.client.ClientSableInterpolationState;
import dev.ryanhcode.sable.network.client.SubLevelSnapshotInterpolator;
import dev.ryanhcode.sable.sublevel.plot.ClientLevelPlot;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public class ClientSubLevel extends SubLevel implements ClientSubLevelAccess {

    /**
     * The renderer for this sub-level
     */
    private SubLevelRenderData renderData;

    private final Vector3d latestNetworkedVelocity = new Vector3d();

    private final Vector3d latestNetworkedAngularVelocity = new Vector3d();

    private final Pose3d renderPose = new Pose3d();

    private final SubLevelSnapshotInterpolator interpolator;
    private final BoundingBox3d sweptBounds = new BoundingBox3d();
    private final Vector3d lastBoundsCenter = new Vector3d();

    private int latestSkyLightScale = -1;

    private float lastRenderPosePartialTick = -1;

    private int lightingSceneId = -1;

    private boolean finalized = false;

    public ClientSubLevel(final World level, final int plotX, final int plotY, final Pose3d pose) {
        super(level, plotX, plotY, pose);

        this.logicalPose().set(pose);
        this.interpolator = new SubLevelSnapshotInterpolator(pose);
    }

    @Override
    protected LevelPlot createPlot(final SubLevelContainer plotContainer, final int plotX, final int plotY, final int logPlotSize) {
        return new ClientLevelPlot(plotContainer, plotX, plotY, plotContainer.getLogPlotSize(), this);
    }

    @Override
    public void tick() {
        this.updateLastPose();
        super.tick();

        this.lastRenderPosePartialTick = -1.0f;
        final Pose3d logicalPose = this.logicalPose();

        final ClientSubLevelContainer container = (ClientSubLevelContainer) ClientSubLevelContainer.getContainer(this.getLevel());
        assert container != null;
        this.interpolator.tick(container.getInterpolation().getTickPointer());
        final Pose3dc interpolatedPose = this.interpolator.getInterpolatedPose();

        logicalPose.set(interpolatedPose);

        this.updateBoundingBox();

        if (this.lastGlobalBounds.minX == 0 && this.lastGlobalBounds.maxX == 0) {
            this.sweptBounds.set(this.globalBounds);
        } else {
            this.sweptBounds.set(this.lastGlobalBounds);
            this.sweptBounds.expandTo(this.globalBounds);
        }

        this.latestSkyLightScale = this.computeSubLevelSkyLight(this.logicalPose());
    }

    public void forceUpdateBounds() {
        this.updateBoundingBox();
        this.lastGlobalBounds.set(this.globalBounds);
        this.sweptBounds.set(this.globalBounds);
    }

    public int scaleSkyLight(final int skyLight) {
        return (int) (skyLight * (this.getLatestSkyLightScale() / 15.0f));
    }

    public int scaleLightColor(int lightColor) {
        final int skyLightScale = this.getLatestSkyLightScale();

        final int newSkyLight = (int) ((lightColor >> 20) * (skyLightScale / 15.0f));
        lightColor = (lightColor & 0xfffff) | (newSkyLight << 20);

        return lightColor;
    }

    public int getLatestSkyLightScale() {
        if (this.latestSkyLightScale == -1) {
            this.latestSkyLightScale = this.computeSubLevelSkyLight(this.logicalPose());
        }
        return this.latestSkyLightScale;
    }

    public int computeSubLevelSkyLight(final Pose3dc pose) {
        final Vector3dc pos = pose.position();
        final ClientWorld level = this.getLevel();

        if (this.boundingBox().volume() < 9) {
            int skyLight = level.getBrightness(LightType.SKY, new BlockPos(pos.x(), pos.y(), pos.z()));

            if (skyLight == 0)
                skyLight = level.getBrightness(LightType.SKY, new BlockPos(pos.x(), pos.y() + 1, pos.z()));

            if (skyLight == 0)
                skyLight = level.getBrightness(LightType.SKY, new BlockPos(pos.x(), pos.y() - 1, pos.z()));

            return skyLight;
        }

        final BoundingBox3dc box = this.boundingBox();
        final Vector3dc center = box.center(this.lastBoundsCenter);
        final double xMin = box.minX();
        final double xMax = box.maxX();
        final double zMin = box.minZ();
        final double zMax = box.maxZ();

        int maxLight = 0;

        final double sampleY = center.y() + 0.1;
        maxLight = Math.max(maxLight, level.getBrightness(LightType.SKY, new BlockPos(center.x(), sampleY, center.z())));

        maxLight = Math.max(maxLight, level.getBrightness(LightType.SKY, new BlockPos(xMin, sampleY, zMin)));
        maxLight = Math.max(maxLight, level.getBrightness(LightType.SKY, new BlockPos(xMax, sampleY, zMin)));
        maxLight = Math.max(maxLight, level.getBrightness(LightType.SKY, new BlockPos(xMin, sampleY, zMax)));
        maxLight = Math.max(maxLight, level.getBrightness(LightType.SKY, new BlockPos(xMax, sampleY, zMax)));

        return maxLight;
    }

    @Override
    public BoundingBox3dc boundingBox() {
        return this.sweptBounds;
    }

    @Override
    public void onPlotBoundsChanged() {
        this.renderData = SubLevelRenderDispatcher.get().resize(this, this.renderData);
    }

    @Override
    public void onRemove() {
        if (this.lightingSceneId != -1) {
            SubLevelContainer.getContainer(this.getLevel())
                    .freeLightingScene(this.lightingSceneId);
            this.lightingSceneId = -1;
        }

        super.onRemove();
        if (this.renderData != null) {
            this.renderData.close();
        }
    }

    /**
     * Re-creates the render data using the current renderer.
     */
    public void updateRenderData() {
        if (this.renderData != null) {
            this.renderData.close();
        }
        this.renderData = SubLevelRenderDispatcher.get().createRenderData(this);
    }

    /**
     * @return the renderer for this sub-level
     */
    public SubLevelRenderData getRenderData() {
        return this.renderData;
    }

    @Override
    public ClientWorld getLevel() {
        return (ClientWorld) super.getLevel();
    }

    @Override
    public ClientLevelPlot getPlot() {
        return (ClientLevelPlot) super.getPlot();
    }

    @ApiStatus.Internal
    public void setLightingSceneId(final int lightingSceneId) {
        this.lightingSceneId = lightingSceneId;
    }

    @ApiStatus.Internal
    public int getLightingSceneId() {
        return this.lightingSceneId;
    }

    @Override
    public Pose3dc renderPose() {
        final float pt = Minecraft.getInstance().getFrameTime();

        if (this.lastRenderPosePartialTick == pt) {
            return this.renderPose;
        }

        return this.renderPose(pt);
    }

    @Override
    public Pose3dc renderPose(final float pt) {
        if (this.lastRenderPosePartialTick == pt) {
            return this.renderPose;
        }

        this.lastRenderPosePartialTick = pt;

        final Pose3d renderPose = this.renderPose.set(this.lastPose());
        final Pose3d target = this.logicalPose();

        renderPose.position().lerp(target.position(), pt);
        renderPose.orientation().slerp(target.orientation(), pt);
        renderPose.rotationPoint().lerp(target.rotationPoint(), pt);
        renderPose.scale().lerp(target.scale(), pt);

        return renderPose;
    }

    public void receiveServerMovementStop() {
        this.latestNetworkedVelocity.zero();
        this.latestNetworkedAngularVelocity.zero();
        this.interpolator.receiveStop();
    }

    @ApiStatus.Internal
    public void wasSplitFrom(final ClientSableInterpolationState state, @NotNull final ClientSubLevel splitFrom, @NotNull final Pose3dc pose) {
        final SubLevelSnapshotInterpolator otherInterpolator = splitFrom.getInterpolator();

        this.interpolator.splitFrom(otherInterpolator, pose);

        this.setInitialPosesFrom(state);
    }

    @ApiStatus.Internal
    public void setInitialPosesFrom(final ClientSableInterpolationState state) {
        if (!state.isStopped()) {
            this.interpolator.getSampleAt(state.mostRecentInterpolationTick, this.logicalPose());
            this.interpolator.getSampleAt(state.lastInterpolationTick, this.lastPose);
        }
    }

    public SubLevelSnapshotInterpolator getInterpolator() {
        return this.interpolator;
    }

    @Override
    public String toString() {
        return "ClientSubLevel" + super.toString();
    }

    public void setFinalized() {
        this.finalized = true;
    }

    public boolean isFinalized() {
        return this.finalized;
    }
}

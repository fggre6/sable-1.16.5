package dev.ryanhcode.sable.api.sublevel;


import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.network.client.ClientSableInterpolationState;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;

import java.util.BitSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class ClientSubLevelContainer extends SubLevelContainer {
    private final ClientSableInterpolationState interpolation = new ClientSableInterpolationState();

    private final BitSet lightingSceneIds;

    public ClientSubLevelContainer(final World level, final int logSideLength, final int logPlotSize, final int originX, final int originZ) {
        super(level, logSideLength, logPlotSize, originX, originZ);
        this.lightingSceneIds =  new BitSet(this.subLevels.length);
    }

    @Override
    protected SubLevel createSubLevel(final int globalPlotX, final int globalPlotZ, final Pose3d pose, final UUID uuid) {
        final ClientSubLevel subLevel = new ClientSubLevel(this.getLevel(), globalPlotX, globalPlotZ, pose);
        subLevel.setUniqueId(uuid);
        return subLevel;
    }

    @Override
    public void tick() {
        this.interpolation.tick();
        super.tick();
    }

    @ApiStatus.Internal
    public void addDebugInfo(final Consumer<String> consumer) {
        consumer.accept("Sub-Levels: " + this.getAllSubLevels().size());
        this.interpolation.addDebugInfo(consumer);
    }

    @SuppressWarnings("unchecked")
    @Override
    public List<ClientSubLevel> getAllSubLevels() {
        return (List<ClientSubLevel>) super.getAllSubLevels();
    }

    @Override
    public ClientWorld getLevel() {
        return (ClientWorld) super.getLevel();
    }

    public ClientSableInterpolationState getInterpolation() {
        return this.interpolation;
    }

    public int getLightingSceneId(final ClientSubLevel subLevel) {
        synchronized (this.lightingSceneIds) {
            if (subLevel.getLightingSceneId() >= 0) {
                return subLevel.getLightingSceneId();
            }

            for (int i = 0; i < this.lightingSceneIds.size(); i++) {
                if (!this.lightingSceneIds.get(i)) {
                    this.lightingSceneIds.set(i);
                    subLevel.setLightingSceneId(i + 1);
                    return subLevel.getLightingSceneId();
                }
            }

            throw new IllegalStateException("Out of lighting scene ids, uh oh!");
        }
    }

    @ApiStatus.Internal
    @Override
    public void freeLightingScene(final int lightingSceneId) {
        this.lightingSceneIds.clear(lightingSceneId - 1);
    }
}

package dev.ryanhcode.sable.network.client;

import dev.ryanhcode.sable.SableClientConfig;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.network.packets.PacketReceiveMode;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;

public class ClientSableInterpolationState {
    public static final boolean RENDER_INTERPOLATION_BOUNDS = false;

    private final Minecraft minecraft = Minecraft.getInstance();

    private double mostRecentTick = -1;

    private boolean receivedFirstUpdate;

    private double interpolationTick;

    private double estimatedServerTickSpeed;

    private float serverMsFromLastUpdate;

    private boolean stopped = true;

    private PacketReceiveMode receivingMode = PacketReceiveMode.UNKNOWN;

    private double latestDelay;
    public double mostRecentInterpolationTick;
    public double lastInterpolationTick;

    public void tick() {
        if (!this.receivedFirstUpdate) {
            return;
        }

        final float rate = 20.0f;
        final float expectedMsBetween = 1000.0f / rate;

        if (!this.stopped) {
            this.estimatedServerTickSpeed = MathHelper.lerp(0.05f, (float) this.estimatedServerTickSpeed, expectedMsBetween / Math.max(1, this.serverMsFromLastUpdate));
        }

        this.interpolationTick += this.estimatedServerTickSpeed;
        this.interpolationTick = MathHelper.clamp(this.interpolationTick, this.mostRecentTick - this.getInterpolationDelay(), this.mostRecentTick + 1.5);

        this.latestDelay = this.mostRecentTick - this.interpolationTick + this.getInterpolationDelay();

        this.lastInterpolationTick = this.mostRecentInterpolationTick;
        this.mostRecentInterpolationTick = this.getTickPointer();
    }

    public double getTickPointer() {
        return this.interpolationTick - this.getInterpolationDelay();
    }

    public void receiveSnapshot(final SubLevelSnapshotInterpolator interpolator, final int gameTick, final Pose3dc data, final PacketReceiveMode packetReceiveMode) {
        this.receivingMode = packetReceiveMode;
        interpolator.receiveSnapshot(gameTick, data);
    }

    @ApiStatus.Internal
    public void addDebugInfo(final Consumer<String> consumer) {
        consumer.accept(String.format("Delay: %.2ft", this.latestDelay));
        consumer.accept(String.format("Estimated Send-rate: %.2ft", this.estimatedServerTickSpeed));

        if (this.interpolationTick - this.getInterpolationDelay() > this.mostRecentTick) {
            consumer.accept(TextFormatting.RED + "Past most-recent tick");
        }

        consumer.accept("Interpolation " + (this.stopped ? "stopped" : "running"));

        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.hasSingleplayerServer()) {
            consumer.accept("Networking locally");
        } else {
            consumer.accept("Networking through " + this.receivingMode.name());
        }
    }

    public double getInterpolationDelay() {
        return SableClientConfig.INTERPOLATION_DELAY.get().doubleValue();
    }

    public void receiveInfo(final int msSinceLast, final int gameTick, final boolean stopped) {
        if (gameTick < this.mostRecentTick) return;

        if (!this.receivedFirstUpdate || this.stopped && !stopped) {
            this.interpolationTick = gameTick;
            this.estimatedServerTickSpeed = 1.0f;

            this.receivedFirstUpdate = true;
        }

        this.stopped = stopped;
        this.mostRecentTick = gameTick;
        this.serverMsFromLastUpdate = msSinceLast;
    }

    public boolean isStopped() {
        return this.stopped;
    }
}

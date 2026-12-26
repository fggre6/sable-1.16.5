package dev.ryanhcode.sable.network.client;

import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;

public class SubLevelSnapshotInterpolator {

    public final ObjectArrayList<Snapshot> buffer = new ObjectArrayList<>();
    private final Pose3d runningSnapshot = new Pose3d();
    private boolean stopped;

    public SubLevelSnapshotInterpolator(final Pose3d pose) {
        this.runningSnapshot.set(pose);
    }

    public void getSampleAt(final double gameTick, final Pose3d dest) {
        int beforeIndex = -1;
        Snapshot before = null;
        Snapshot after = null;

        for (int i = 0; i < this.buffer.size(); i++) {
            final Snapshot snapshot = this.buffer.get(i);
            if (snapshot.gameTick == gameTick) {
                dest.set(snapshot.pose);
                return;
            }

            if (snapshot.gameTick < gameTick) {
                beforeIndex = i;
                before = snapshot;
            } else if (snapshot.gameTick > gameTick) {
                after = snapshot;
                break;
            }
        }

        if (before == null || after == null) {
            if (before != null) {
                dest.set(before.pose);

                final int beforeBeforeIndex = beforeIndex - 1;
                if (beforeBeforeIndex >= 0 && !this.stopped) {
                    final Snapshot beforeBefore = this.buffer.get(beforeBeforeIndex);

                    final double deadReckoningTicks = MathHelper.clamp(gameTick - before.gameTick, 0, 1);
                    final double fraction = deadReckoningTicks / (before.gameTick - beforeBefore.gameTick);

                    dest.set(beforeBefore.pose)
                            .lerp(before.pose, 1.0 + fraction);
                }
            } else if (after != null) {
                dest.set(after.pose);
            }
        } else {
            final double factor = (gameTick - before.gameTick) / (double) (after.gameTick - before.gameTick);

            before.pose.lerp(after.pose, factor, dest);
        }
    }

    public void receiveSnapshot(final int gameTick, final Pose3dc data) {
        synchronized (this.buffer) {
            if (this.buffer.isEmpty() || this.buffer.get(this.buffer.size() - 1).gameTick != gameTick)
                this.buffer.add(new Snapshot(gameTick, data));
        }

        this.stopped = false;
    }

    public void setFirstPoses(final Pose3dc poseA, final Pose3dc poseB) {
        this.runningSnapshot.rotationPoint().set(poseA.rotationPoint());
        this.runningSnapshot.position().set(poseB.position());
    }

    public Pose3dc getInterpolatedPose() {
        return this.runningSnapshot;
    }

    public void receiveStop() {
        this.stopped = true;
    }

    public void splitFrom(final SubLevelSnapshotInterpolator other, @NotNull final Pose3dc pose) {
        for (final Snapshot otherSnapshot : other.buffer) {
            if (otherSnapshot.gameTick >= this.buffer.get(0).gameTick) continue;
            final Pose3dc containingPose = otherSnapshot.pose;
            final Pose3d madeUpPastPose = new Pose3d(pose);

            madeUpPastPose.orientation().set(containingPose.orientation());
            containingPose.transformPosition(madeUpPastPose.position());

            this.buffer.add(new Snapshot(otherSnapshot.gameTick, madeUpPastPose));
        }

        this.buffer.sort(Comparator.comparingDouble(a -> a.gameTick));
    }

    public void tick(final double backTick) {
        final int bufferStartTime = (int) (backTick - 6);
        while (!this.buffer.isEmpty() && this.buffer.get(0).gameTick < bufferStartTime) {
            this.buffer.remove(0);
        }

        if (this.buffer.isEmpty()) {
            return;
        }

        this.getSampleAt(backTick, this.runningSnapshot);
    }

    public class Snapshot {
    private final int gameTick;
    private final Pose3dc pose;

    public Snapshot(int gameTick, Pose3dc pose) {
        this.gameTick = gameTick;
        this.pose = pose;
    }

    public int gameTick() { return this.gameTick; }

    public Pose3dc pose() { return this.pose; }

    }
}

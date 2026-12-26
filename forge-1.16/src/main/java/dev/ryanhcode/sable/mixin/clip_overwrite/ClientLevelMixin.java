package dev.ryanhcode.sable.mixin.clip_overwrite;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import it.unimi.dsi.fastutil.Function;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Implements an extension to allow for storage of a "pose supplier" for raycasts.
 */
@Mixin(ClientWorld.class)
public class ClientLevelMixin implements LevelPoseProviderExtension {

    // Note: 1.16.5 bundles fastutil 8.2.1, whose ObjectList does not have getLast()/removeLast().
    // An empty stack implicitly falls back to SubLevel.logicalPose(), avoiding an anonymous
    // initializer class (which Mixin 0.8.4 does not handle reliably).
    @Unique
    private final ObjectList<Function<SubLevel, Pose3dc>> sable$poseSupplierStack = new ObjectArrayList<>();

    @Unique
    private Function<SubLevel, Pose3dc> sable$currentPoseSupplier() {
        final int size = this.sable$poseSupplierStack.size();
        if (size > 0) {
            return this.sable$poseSupplierStack.get(size - 1);
        }
        return subLevel -> subLevel.logicalPose();
    }

    @Override
    public void sable$pushPoseSupplier(final Function<SubLevel, Pose3dc> supplier) {
        this.sable$poseSupplierStack.add(supplier);
    }

    @Override
    public void sable$popPoseSupplier() {
        final int size = this.sable$poseSupplierStack.size();
        if (size > 0) {
            this.sable$poseSupplierStack.remove(size - 1);
        }
    }

    @Override
    public Pose3dc sable$getPose(final SubLevel subLevel) {
        return this.sable$currentPoseSupplier().apply(subLevel);
    }
}
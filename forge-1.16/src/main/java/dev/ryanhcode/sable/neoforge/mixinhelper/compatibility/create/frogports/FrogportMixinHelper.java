package dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.frogports;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packagePort.PackagePortTarget;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.IWorld;
import net.minecraft.util.math.vector.Vector3d;
public class FrogportMixinHelper {

    private FrogportMixinHelper() {
    }

    public static Vector3d getExactTargetLocation(final PackagePortTarget instance,
                                              final PackagePortBlockEntity packagePortBlockEntity,
                                              final IWorld levelAccessor,
                                              final BlockPos blockPos,
                                              final Operation<Vector3d> original) {
        final ActiveSableCompanion helper = Sable.HELPER;
        final Vector3d originalTarget = original.call(instance, packagePortBlockEntity, levelAccessor, blockPos);
        final World level = packagePortBlockEntity.getLevel();
        final Vector3d globalTarget = helper.projectOutOfSubLevel(level, originalTarget);

        final SubLevel subLevel = helper.getContaining(level, packagePortBlockEntity.getBlockPos());

        Vector3d localTarget = globalTarget;

        if (subLevel != null) {
            localTarget = subLevel.logicalPose().transformPositionInverse(localTarget);
        }

        return localTarget;
    }


}
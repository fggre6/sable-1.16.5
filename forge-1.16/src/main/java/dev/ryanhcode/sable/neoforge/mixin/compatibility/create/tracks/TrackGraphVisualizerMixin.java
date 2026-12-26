package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.tracks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.graph.*;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TrackGraphVisualizer.class)
public class TrackGraphVisualizerMixin {

    @WrapOperation(method = "debugViewGraph", at = @At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/graph/TrackGraphBounds;box:Lnet/minecraft/world/phys/AxisAlignedBB;", opcode = Opcodes.GETFIELD))
    private static AxisAlignedBB debugViewGraph(final TrackGraphBounds instance,
                                       final Operation<AxisAlignedBB> original) {
        if (instance.box == null) return original.call(instance);

        final World level = Minecraft.getInstance().level;
        if (level == null) return original.call(instance);

        final Vector3d center = instance.box.getCenter();
        final SubLevel containing = Sable.HELPER.getContaining(level, center);

        if (containing == null) return original.call(instance);

        return new BoundingBox3d(instance.box).transform(containing.logicalPose()).toMojang();
    }

    @WrapOperation(method = "debugViewGraph", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceTo(Lnet/minecraft/world/phys/Vector3d;)D"))
    private static double debugViewGraph(final Vector3d location,
                                         final Vector3d camera,
                                         final Operation<Double> original) {
        final World level = Minecraft.getInstance().level;
        if (level == null) return original.call(location, camera);
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(level, location, camera));
    }

}
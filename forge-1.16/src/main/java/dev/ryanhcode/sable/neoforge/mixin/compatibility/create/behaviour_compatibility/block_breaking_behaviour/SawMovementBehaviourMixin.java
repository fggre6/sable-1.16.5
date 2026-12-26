package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.behaviour_compatibility.block_breaking_behaviour;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.kinetics.saw.SawMovementBehaviour;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SawMovementBehaviour.class)
public class SawMovementBehaviourMixin {
    @Redirect(method = "dropItemFromCutTree", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceTo(Lnet/minecraft/world/phys/Vector3d;)D"))
    public double sable$fixSpeed(final Vector3d instance, final Vector3d vec3, @Local(argsOnly = true) final MovementContext context) {
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(context.world, instance, vec3));
    }

    @Redirect(method = "dropItemFromCutTree", at = @At(value = "FIELD", target = "Lcom/simibubi/create/content/contraptions/behaviour/MovementContext;relativeMotion:Lnet/minecraft/world/phys/Vector3d;"))
    public Vector3d sable$fixRelativeMotion(final MovementContext instance, @Local(argsOnly = true) final MovementContext context, @Local(ordinal = 0) final Vector3d dropPos) {
        final ActiveSableCompanion helper = Sable.HELPER;
        final SubLevel parentSublevel = helper.getContaining(context.world, context.contraption.anchor);
        final SubLevel targetSublevel = helper.getContaining(context.world, dropPos);
        Vector3d orignalMotion = context.relativeMotion;

        if (parentSublevel != null) {
            orignalMotion = parentSublevel.logicalPose().transformNormal(orignalMotion);
        }

        if (targetSublevel != null) {
            orignalMotion = targetSublevel.logicalPose().transformNormalInverse(orignalMotion);
        }

        return orignalMotion;
    }
}
package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.saw;

import com.simibubi.create.content.kinetics.base.BlockBreakingKineticBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes the velocity applied to items when dropped from a cut tree with a Create {@link SawBlockEntity}
 */
@Mixin(SawBlockEntity.class)
public abstract class SawBlockEntityMixin extends BlockBreakingKineticBlockEntity {

    public SawBlockEntityMixin(final TileEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    @Redirect(method = "dropItemFromCutTree", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/org.joml.Vector3d;atLowerCornerOf(Lnet/minecraft/core/Vector3i;)Lnet/minecraft/world/phys/org.joml.Vector3d;"))
    private org.joml.Vector3d sable$itemDeltaMovement(final Vector3i vec3i) {
        final ActiveSableCompanion helper = Sable.HELPER;
        final org.joml.Vector3d diff = helper.projectOutOfSubLevel(this.level, JOMLConversion.atCenterOf(this.breakingPos))
                .sub(helper.projectOutOfSubLevel(this.level, JOMLConversion.atCenterOf(this.worldPosition)));

        final SubLevel subLevel = helper.getContaining(this);

        // we're spawning the items inside the sub-level, so we need to transform the velocity back into the sub-level
        // if we're in one
        if (subLevel != null) {
            subLevel.logicalPose().transformNormalInverse(diff);
        }

        return JOMLConversion.toMojang(diff);
    }
}
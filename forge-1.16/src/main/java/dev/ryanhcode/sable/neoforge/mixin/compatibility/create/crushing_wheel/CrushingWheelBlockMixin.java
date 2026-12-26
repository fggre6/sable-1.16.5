package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.crushing_wheel;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(CrushingWheelBlock.class)
public abstract class CrushingWheelBlockMixin extends RotatedPillarKineticBlock implements IBE<CrushingWheelBlockEntity> {

    public CrushingWheelBlockMixin(final Properties arg) {
        super(arg);
    }

    /**
     * @author RyanH
     * @reason Take into account sub-levels existing
     */
    @Overwrite
    public void entityInside(final BlockState state, final World level, final BlockPos pos, final Entity entityIn) {
        final SubLevel subLevel = Sable.HELPER.getContaining(level, pos);
        Vector3d entityPos = entityIn.position();
        if (subLevel != null) {
            entityPos = subLevel.logicalPose().transformPositionInverse(entityPos);
        }

        if (entityPos.y() < pos.getY() + 1.25f || !entityIn.onGround())
            return;

        final float speed = this.getBlockEntityOptional(level, pos).map(CrushingWheelBlockEntity::getSpeed)
                .orElse(0f);

        double x = 0;
        double z = 0;

        final double entityX = entityPos.x();
        final double entityZ = entityPos.z();

        if (state.getValue(AXIS) == Direction.Axis.X) {
            z = speed / 20f;
            x += (pos.getX() + .5f - entityX) * .1f;
        }

        if (state.getValue(AXIS) == Direction.Axis.Z) {
            x = speed / -20f;
            z += (pos.getZ() + .5f - entityZ) * .1f;
        }

        Vector3d impulse = new Vector3d(x, 0, z);
        if (subLevel != null) {
            impulse = subLevel.logicalPose().transformNormal(impulse);
        }

        entityIn.setDeltaMovement(entityIn.getDeltaMovement().add(impulse));
    }

}
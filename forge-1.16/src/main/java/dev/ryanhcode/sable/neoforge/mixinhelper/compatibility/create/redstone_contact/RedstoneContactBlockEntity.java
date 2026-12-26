package dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.redstone_contact;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.redstone.contact.RedstoneContactBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraft.world.gen.structure.templatesystem.StructureTemplate;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import java.util.List;

public class RedstoneContactBlockEntity extends SmartBlockEntity {

    public static final double CONTRAPTION_CHECK_BOUNDS = 1;

    public RedstoneContactBlockEntity(final TileEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(final List<BlockEntityBehaviour> behaviours) {

    }

    @Override
    public void tick() {
        super.tick();

        if (!this.isRemoved() && this.getLevel() != null) {
            final SubLevel parentSublevel = Sable.HELPER.getContaining(this);

            final Direction facing = this.getBlockState().getValue(RedstoneContactBlock.FACING);
            final org.joml.Vector3d facingDir = JOMLConversion.atLowerCornerOf(facing.getNormal());
            if (parentSublevel != null) { // Comparison logic done in world space
                parentSublevel.logicalPose().transformNormal(facingDir);
            }

            final org.joml.Vector3d frontWorldPosition = JOMLConversion.atCenterOf(this.getBlockPos().relative(facing));
            if (parentSublevel != null) {
                parentSublevel.logicalPose().transformPosition(frontWorldPosition);
            }

            final boolean found = this.checkForContactsInWorldOrSubLevel(frontWorldPosition, facing, parentSublevel, facingDir) ||
                    this.checkForContactsInContraption(frontWorldPosition, facingDir);

            if (found != this.getBlockState().getValue(RedstoneContactBlock.POWERED)) {
                if (found) {
                    this.getLevel().setBlockAndUpdate(this.getBlockPos(), this.getBlockState().setValue(RedstoneContactBlock.POWERED, true));
                } else {
                    this.getLevel().setBlockAndUpdate(this.getBlockPos(), this.getBlockState().setValue(RedstoneContactBlock.POWERED, false));
                }
            }
        }
    }

    private boolean checkForContactsInContraption(final org.joml.Vector3d frontWorldPosition, final org.joml.Vector3d facingDir) {
        final org.joml.Vector3d frontMoj = JOMLConversion.toMojang(frontWorldPosition);
        final org.joml.Vector3d min = frontMoj.subtract(CONTRAPTION_CHECK_BOUNDS / 2, CONTRAPTION_CHECK_BOUNDS / 2, CONTRAPTION_CHECK_BOUNDS / 2);
        final org.joml.Vector3d max = min.add(CONTRAPTION_CHECK_BOUNDS, CONTRAPTION_CHECK_BOUNDS, CONTRAPTION_CHECK_BOUNDS);

        final AxisAlignedBB searchBounds = new AxisAlignedBB(min, max);

        final List<AbstractContraptionEntity> contraptions = this.getLevel().getEntitiesOfClass(AbstractContraptionEntity.class, searchBounds);

        for (final AbstractContraptionEntity ace : contraptions) {
            final org.joml.Vector3d contactLocalPos = ace.toLocalVector(frontMoj, 1f);
            final StructureTemplate.StructureBlockInfo candidateBlock = ace.getContraption().getBlocks().get(BlockPos.containing(contactLocalPos));

            if (candidateBlock == null) {
                continue;
            }

            final BlockState otherState = candidateBlock.state();
            if (!(AllBlocks.REDSTONE_CONTACT.has(otherState) || AllBlocks.ELEVATOR_CONTACT.has(otherState))) {
                continue;
            }

            final Direction otherFacingDirection = otherState.getValue(RedstoneContactBlock.FACING);
            org.joml.Vector3d otherFacingMoj = org.joml.Vector3d.atLowerCornerOf(otherFacingDirection.getNormal());
            otherFacingMoj = ace.applyRotation(otherFacingMoj, 1f);

            final org.joml.Vector3d otherFacing = JOMLConversion.toJOML(otherFacingMoj);
            if (facingDir.dot(otherFacing) < -0.95) { // If facing towards each other
                return true;
            }
        }
        return false;
    }

    private boolean checkForContactsInWorldOrSubLevel(final org.joml.Vector3d frontWorldPosition, final Direction facing, final SubLevel parentSublevel, final org.joml.Vector3d facingDir) {
        return Sable.HELPER.findIncludingSubLevels(this.getLevel(), this.getBlockPos().getCenter().relative(facing, 1), true, parentSublevel, (subLevel, pos) -> {
            if (subLevel != null) {
                //Look for contraptions on this sublevel
                final org.joml.Vector3d localFrontWorldPosition = subLevel.logicalPose().transformPositionInverse(frontWorldPosition, new org.joml.Vector3d());
                final org.joml.Vector3d localFacingDir = subLevel.logicalPose().transformNormalInverse(facingDir, new org.joml.Vector3d());
                if (this.checkForContactsInContraption(localFrontWorldPosition, localFacingDir)) {
                    return true;
                }
            }

            final BlockState otherState = this.getLevel().getBlockState(pos);
            if (!(AllBlocks.REDSTONE_CONTACT.has(otherState) || AllBlocks.ELEVATOR_CONTACT.has(otherState))) {
                return false;
            }

            final Direction otherFacing = otherState.getValue(RedstoneContactBlock.FACING);
            final org.joml.Vector3d otherFacingDir = JOMLConversion.atLowerCornerOf(otherFacing.getNormal());
            if (subLevel != null) {
                subLevel.logicalPose().transformNormal(otherFacingDir);
            }

            return facingDir.dot(otherFacingDir) < -0.99; // If facing towards each other
        });
    }
}
package dev.ryanhcode.sable.mixin.sign_interaction;

import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Block;
import net.minecraft.block.StandingSignBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.tileentity.SignTileEntity;
import net.minecraft.block.BlockState;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Fixes the method that determines if the player interacts with the front or back of a sign to take sub-levels into account.
 */
@Mixin(SignTileEntity.class)
public abstract class SignBlockEntityMixin extends TileEntity {

    public SignBlockEntityMixin(final TileEntityType<?> blockEntityType, final BlockPos blockPos, final BlockState blockState) {
        super(blockEntityType, blockPos, blockState);
    }

    /**
     * @author RyanH
     * @reason Overwrite to fix sign face interaction
     */
    @Overwrite
    public boolean isFacingFrontText(final PlayerEntity player) {
        final BlockState state = this.getBlockState();
        final Block block = state.getBlock();
        if (block instanceof StandingSignBlock) {
            final StandingSignBlock signBlock = (StandingSignBlock) block;
            final ActiveSableCompanion helper = Sable.HELPER;
            final BlockPos pos = this.getBlockPos();
            final Vector3d signCenterPos = JOMLConversion.toJOML(signBlock.getSignHitboxCenterPosition(state).add(pos.getX(), pos.getY(), pos.getZ()));
            final Vector3d center = helper.projectOutOfSubLevel(this.level, signCenterPos);
            final Vector3d deltaDir = JOMLConversion.toJOML(player.position()).sub(center).normalize();

            final float signYRot = signBlock.getYRotationDegrees(state);
            final Vector3d signNormal = new Vector3d(0.0, 0.0, 1.0).rotateY(Math.toRadians(-signYRot));

            final SubLevel subLevel = helper.getContaining(this.level, pos);

            if (subLevel != null) {
                subLevel.logicalPose().transformNormal(signNormal);
            }

            return signNormal.dot(deltaDir.x, deltaDir.y, deltaDir.z) > 0.0;
        } else {
            return false;
        }
    }

}
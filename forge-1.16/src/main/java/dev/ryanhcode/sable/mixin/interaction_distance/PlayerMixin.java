package dev.ryanhcode.sable.mixin.interaction_distance;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fixes interaction distance on entity and block interactions
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerMixin extends LivingEntity {

    protected PlayerMixin(final EntityType<? extends LivingEntity> entityType, final World level) {
        super(entityType, level);
    }

    @Shadow
    public abstract double blockInteractionRange();

    @Inject(method = "canInteractWithBlock", at = @At("HEAD"), cancellable = true)
    private void sable$canInteractWithBlock(final BlockPos pos, final double slop, final CallbackInfoReturnable<Boolean> cir) {
        final Object subLevelAccess = Sable.HELPER.getContaining(this.level(), pos);

        if (subLevelAccess instanceof SubLevel) {
            final SubLevel subLevel = (SubLevel) subLevelAccess;
            final double rangeWithSlop = this.blockInteractionRange() + slop;
            final Vector3d eyePos = subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(this.getEyePosition(1.0F)));

            final boolean closeEnough = (new AxisAlignedBB(pos)).distanceToSqr(eyePos) < rangeWithSlop * rangeWithSlop;

            if (closeEnough) cir.setReturnValue(true);
        }
    }

    @Inject(method = "canInteractWithEntity(Lnet/minecraft/util/math/AxisAlignedBB;D)Z", at = @At("HEAD"), cancellable = true)
    private void sable$canInteractWithEntity(final AxisAlignedBB aabb, final double slop, final CallbackInfoReturnable<Boolean> cir) {
        final Object subLevelAccess = Sable.HELPER.getContaining(this.level(), aabb.getBottomCenter());

        if (subLevelAccess instanceof SubLevel) {
            final SubLevel subLevel = (SubLevel) subLevelAccess;
            final double rangeWithSlop = this.blockInteractionRange() + slop;
            final Vector3d eyePos = subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(this.getEyePosition(1.0F)));

            final boolean closeEnough = aabb.distanceToSqr(eyePos) < rangeWithSlop * rangeWithSlop;

            if (closeEnough) cir.setReturnValue(true);
        }
    }

}
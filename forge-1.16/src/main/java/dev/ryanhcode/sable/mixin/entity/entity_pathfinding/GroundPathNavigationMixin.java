package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.GroundPathNavigator;
import net.minecraft.pathfinding.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GroundPathNavigator.class)
public abstract class GroundPathNavigationMixin {

    @Shadow public abstract Path createPath(BlockPos blockPos, int i);

    @Inject(method = "createPath(Lnet/minecraft/entity/Entity;I)Lnet/minecraft/pathfinding/Path;", at = @At("HEAD"), cancellable = true)
    private void sable$createPath(final Entity entity, final int i, final CallbackInfoReturnable<Path> cir){
        final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(entity);
        if (trackingSubLevel != null) {
            final BlockPos localPos = BlockPos.containing(trackingSubLevel.logicalPose().transformPositionInverse(entity.position()));
            cir.setReturnValue(this.createPath(localPos, i));
        }
    }

}
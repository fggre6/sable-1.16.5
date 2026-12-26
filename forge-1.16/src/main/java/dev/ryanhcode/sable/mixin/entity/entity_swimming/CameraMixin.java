package dev.ryanhcode.sable.mixin.entity.entity_swimming;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ActiveRenderInfo.class)
public abstract class CameraMixin {

    @Shadow
    private Vector3d position;

    @Shadow
    private IBlockReader level;

    @Inject(method = "getFluidInCamera", at = @At("RETURN"), cancellable = true)
    public void sable$getFluidInCamera(final CallbackInfoReturnable<FluidState> cir) {
        if (cir.getReturnValue().isEmpty()) {
            final BoundingBox3d bounds = new BoundingBox3d(this.position.x - 0.5, this.position.y - 0.5, this.position.z - 0.5,
                    this.position.x + 0.5, this.position.y + 0.5, this.position.z + 0.5);

            final Iterable<SubLevel> intersecting = Sable.HELPER.getAllIntersecting((World) this.level, bounds);

            for (final SubLevel subLevel : intersecting) {
                final FluidState fogType = this.sable$getFluidInCameraAt(((ClientSubLevel) subLevel).renderPose());

                if (!fogType.isEmpty()) {
                    cir.setReturnValue(fogType);
                    return;
                }
            }
        }
    }

    @Unique
    private FluidState sable$getFluidInCameraAt(final Pose3dc pose) {
        final Vector3d localPosition = pose.transformPositionInverse(this.position);
        final BlockPos localBlockPosition = BlockPos.containing(localPosition);

        final FluidState fluidState = this.level.getFluidState(localBlockPosition);
        if (fluidState.is(FluidTags.WATER) && localPosition.y < (double) ((float) localBlockPosition.getY() + fluidState.getHeight(this.level, localBlockPosition))) {
            return Fluids.WATER.defaultFluidState();
        } else if (fluidState.is(FluidTags.LAVA) && localPosition.y <= (double) (fluidState.getHeight(this.level, localBlockPosition) + (float) localBlockPosition.getY())) {
            return Fluids.LAVA.defaultFluidState();
        }

        return Fluids.EMPTY.defaultFluidState();
    }
}
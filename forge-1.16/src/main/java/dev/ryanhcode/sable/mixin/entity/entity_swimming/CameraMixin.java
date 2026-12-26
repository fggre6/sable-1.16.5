package dev.ryanhcode.sable.mixin.entity.entity_swimming;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16.5 适配说明：
 * - BlockPos.containing(Vector3d) 在 1.16.5 不存在，使用 new BlockPos(double,double,double)（向下取整）。
 * - Pose3dc 的坐标变换方法接收 JOML Vector3dc，需经 JOMLConversion 转换。
 */
@Mixin(ActiveRenderInfo.class)
public abstract class CameraMixin {

    @Shadow(aliases = {"field_216792_d"})
    private Vector3d position;

    @Shadow(aliases = {"field_216790_b"})
    private IBlockReader level;

    @Inject(method = "getFluidInCamera", at = @At("RETURN"), cancellable = true)
    public void sable$getFluidInCamera(final CallbackInfoReturnable<FluidState> cir) {
        final FluidState current = cir.getReturnValue();

        if (current == null || !current.isEmpty() || this.position == null || !(this.level instanceof World)) {
            return;
        }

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

    @Unique
    private FluidState sable$getFluidInCameraAt(final Pose3dc pose) {
        final org.joml.Vector3d localPosition = pose.transformPositionInverse(JOMLConversion.toJOML(this.position));
        final BlockPos localBlockPosition = new BlockPos(localPosition.x, localPosition.y, localPosition.z);

        final FluidState fluidState = this.level.getFluidState(localBlockPosition);
        if (fluidState.is(FluidTags.WATER) && localPosition.y < (double) ((float) localBlockPosition.getY() + fluidState.getHeight(this.level, localBlockPosition))) {
            return Fluids.WATER.defaultFluidState();
        } else if (fluidState.is(FluidTags.LAVA) && localPosition.y <= (double) (fluidState.getHeight(this.level, localBlockPosition) + (float) localBlockPosition.getY())) {
            return Fluids.LAVA.defaultFluidState();
        }

        return Fluids.EMPTY.defaultFluidState();
    }
}

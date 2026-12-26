package dev.ryanhcode.sable.mixinhelpers.entity.sublevels_block_sky;

import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.world.World;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;import net.minecraft.util.math.shapes.ISelectionContext;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class SubLevelsBlockSkyMixinHelper {

    @ApiStatus.Internal
    public static boolean checkSkyWithSublevels(final World level, final BlockPos pos) {
        final Vector3d start = Vector3d.atBottomCenterOf(pos);

        final RayTraceContext context = new RayTraceContext(
                start,
                new Vector3d(start.x, level.getMaxBuildHeight(), start.z),
                RayTraceContext.Block.COLLIDER,
                RayTraceContext.Fluid.ANY,
                CollisionContext.empty()
        );

        ((ClipContextExtension) context).sable$setIgnoreMainLevel(true);

        return level.clip(context).getType() != RayTraceResult.Type.MISS;
    }

}
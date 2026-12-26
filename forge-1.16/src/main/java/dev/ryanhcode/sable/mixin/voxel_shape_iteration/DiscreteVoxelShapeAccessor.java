package dev.ryanhcode.sable.mixin.voxel_shape_iteration;

import net.minecraft.util.math.shapes.VoxelShapePart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(VoxelShapePart.class)
public interface DiscreteVoxelShapeAccessor {

    @Accessor
    int getXSize();

    @Accessor
    int getYSize();

    @Accessor
    int getZSize();
}

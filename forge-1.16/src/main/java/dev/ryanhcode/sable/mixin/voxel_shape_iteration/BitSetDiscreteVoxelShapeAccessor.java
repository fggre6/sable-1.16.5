package dev.ryanhcode.sable.mixin.voxel_shape_iteration;

import net.minecraft.util.math.shapes.BitSetVoxelShapePart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.BitSet;

@Mixin(BitSetVoxelShapePart.class)
public interface BitSetDiscreteVoxelShapeAccessor extends DiscreteVoxelShapeAccessor {

    @Accessor
    BitSet getStorage();

    @Invoker
    boolean invokeIsZStripFull(int i, int j, int k, int l);

    @Invoker
    void invokeSetZStrip(int i, int j, int k, int l, boolean bl);
}
package dev.ryanhcode.sable.mixin.voxel_shape_iteration;

import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.mixinhelpers.voxel_shape_iteration.FastVoxelShapeIterator;
import dev.ryanhcode.sable.mixinterface.voxel_shape_iteration.FastVoxelShapeIterable;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.util.Direction;
import net.minecraft.util.math.shapes.VoxelShapePart;
import net.minecraft.util.math.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Iterator;

@Mixin(VoxelShape.class)
public abstract class VoxelShapeMixin implements FastVoxelShapeIterable {

    @Unique
    private final Long2ObjectMap<FastVoxelShapeIterator> sable$boxIterator = new Long2ObjectArrayMap<>();
    // Use @Shadow(remap = false) with SRG names because the refmap does not
    // generate entries for these members, causing "not located" errors at runtime.
    @Shadow(remap = false)
    @Final
    protected VoxelShapePart field_197768_g; // shape

    @Shadow(remap = false)
    public abstract DoubleList func_197757_a(Direction.Axis axis); // getCoords

    @Override
    public Iterator<BoundingBox3dc> sable$allBoxes() {
        synchronized (this) {
            final long id = Thread.currentThread().getId();
            FastVoxelShapeIterator iterator = this.sable$boxIterator.get(id);

            if (iterator == null) {
                // Make sure the client and server thread don't try to create a new iterator at the same time
                iterator = this.sable$boxIterator.get(id);
                if (iterator == null) {
                    this.sable$boxIterator.put(id, iterator = new FastVoxelShapeIterator(
                            this.field_197768_g,
                            this.func_197757_a(Direction.Axis.X).toDoubleArray(),
                            this.func_197757_a(Direction.Axis.Y).toDoubleArray(),
                            this.func_197757_a(Direction.Axis.Z).toDoubleArray()));
                }
            }

            iterator.reset();
            return iterator;
        }
    }
}
package dev.ryanhcode.sable.mixinhelpers.entity.entity_collision;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.FlowingFluid;
import net.minecraft.util.math.shapes.EntitySelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;

public class TheFasterEntityCollisionContext extends EntitySelectionContext {

    private final Entity entity;

    public TheFasterEntityCollisionContext(final Entity entity) {
        super(entity, false, 0.0, ItemStack.EMPTY.getItem(), fluid -> false);
        this.entity = entity;
    }

    @Override
    public boolean isHoldingItem(final Item item) {
        return this.entity instanceof LivingEntity && ((LivingEntity) this.entity).getMainHandItem().getItem() == item;
    }

    @Override
    public boolean canStandOnFluid(final FluidState fluidState, final FlowingFluid fluidState2) {
        return this.entity instanceof LivingEntity && ((LivingEntity) this.entity).canStandOnFluid(fluidState.getType()) && !fluidState.getType().isSame(fluidState2);
    }

    @Override
    public boolean isDescending() {
        return this.entity.isDescending();
    }

    @Override
    public boolean isAbove(final VoxelShape shape, final BlockPos pos, final boolean bl) {
        return this.entity.getY() > (double) pos.getY() + shape.max(Direction.Axis.Y) - 1.0E-5F;
    }
}

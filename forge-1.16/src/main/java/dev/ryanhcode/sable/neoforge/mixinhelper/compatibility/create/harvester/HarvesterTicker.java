package dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.harvester;

import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.behavior_compatibility.harvester_block_entity.DummyMovementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.BlockEntityTicker;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;
public class HarvesterTicker<T extends TileEntity & HarvesterLerpedSpeed> implements BlockEntityTicker<T> {

    public static final HarvesterMovementBehaviour blockEntityBehaviour = new HarvesterMovementBehaviour();
    public static final DummyMovementContext dummyMovementContext = new DummyMovementContext();

    @Override
    public void tick(final World level, final BlockPos arg2, final BlockState arg3, final T be) {
        if (!be.hasLevel()) {
            be.setLevel(level);
        }

        be.sable$clientTick();
    }

    public static void dropItem(final World level, final ItemStack itemStack, final BlockPos sable$selfPos) {
        if (sable$selfPos != null) {
            final Vector3d center = sable$selfPos.getCenter();

            final ItemEntity itemEntity = new ItemEntity(level, center.x, center.y, center.z, itemStack);
            level.addFreshEntity(itemEntity);
        }
    }
}
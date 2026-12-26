package dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.behavior_compatibility.harvester_block_entity;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.world.gen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

public class DummyMovementContext extends MovementContext {

    public DummyMovementContext() {
        super(null, new StructureTemplate.StructureBlockInfo(BlockPos.ZERO, Blocks.AIR.defaultBlockState(), null), null);
    }

    public void update(final World level, final BlockPos pos, final BlockState state, @Nullable final CompoundNBT blockEntityData) {
        this.world = level;
        this.state = state;
        this.localPos = pos;
        this.blockEntityData = blockEntityData;
    }
}
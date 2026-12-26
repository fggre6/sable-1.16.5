package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.redstone_contacts;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.redstone.contact.RedstoneContactBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.WrenchableDirectionalBlock;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.redstone_contact.RedstoneContactBlockEntity;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.redstone_contact.RedstoneContactBlockEntityTypeGetter;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.BlockEntityTicker;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RedstoneContactBlock.class)
public class RedstoneContactBlockMixin extends WrenchableDirectionalBlock implements IBE<RedstoneContactBlockEntity> {

    @Unique
    private static final AllBlockEntityTypes sable$cursed = new AllBlockEntityTypes();

    public RedstoneContactBlockMixin(final Properties properties) {
        super(properties);
    }

    @Override
    public Class<RedstoneContactBlockEntity> getBlockEntityClass() {
        return RedstoneContactBlockEntity.class;
    }

    @Override
    public TileEntityType<? extends RedstoneContactBlockEntity> getBlockEntityType() {
        return ((RedstoneContactBlockEntityTypeGetter) sable$cursed).sable$getRedstoneContactType().get();
    }

    @Override
    public <S extends TileEntity> BlockEntityTicker<S> getTicker(final World level, final BlockState p_153213_, final TileEntityType<S> p_153214_) {
        if (!level.isClientSide) {
            return IBE.super.getTicker(level, p_153213_, p_153214_);
        } else {
            return null;
        }
    }
}
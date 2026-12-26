package dev.ryanhcode.sable.mixin.assembly;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.util.ResourceLocation;
import net.minecraft.inventory.IClearable;
import net.minecraft.tileentity.AbstractFurnaceTileEntity;
import net.minecraft.tileentity.LockableTileEntity;
import net.minecraft.tileentity.TileEntityType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractFurnaceTileEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin extends LockableTileEntity implements IClearable {

    @Shadow(remap = false) @Final private Object2IntOpenHashMap<ResourceLocation> field_214022_n; // recipesUsed

    protected AbstractFurnaceBlockEntityMixin(final TileEntityType<?> blockEntityType) {
        super(blockEntityType);
    }

    @Override
    public void clearContent() {
        // 1.16.5: LockableTileEntity doesn't implement IClearable, no super.clearContent()
        this.field_214022_n.clear();
    }

}
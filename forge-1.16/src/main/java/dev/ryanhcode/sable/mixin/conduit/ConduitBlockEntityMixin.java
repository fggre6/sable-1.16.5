package dev.ryanhcode.sable.mixin.conduit;

import dev.ryanhcode.sable.Sable;
import net.minecraft.tileentity.ConduitTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ConduitTileEntity.class)
public abstract class ConduitBlockEntityMixin extends TileEntity {
    protected ConduitBlockEntityMixin(final TileEntityType<?> type) {
        super(type);
    }

    @Redirect(method = "applyEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/BlockPos;closerThan(Lnet/minecraft/util/math/vector/Vector3i;D)Z"))
    private boolean sable$closerThan(final BlockPos conduitPos, final Vector3i playerBlockPos, final double radius) {
        return Sable.HELPER.distanceSquaredWithSubLevels(this.getLevel(), Vector3d.atCenterOf(conduitPos), Vector3d.atCenterOf(playerBlockPos)) < radius * radius;
    }
}

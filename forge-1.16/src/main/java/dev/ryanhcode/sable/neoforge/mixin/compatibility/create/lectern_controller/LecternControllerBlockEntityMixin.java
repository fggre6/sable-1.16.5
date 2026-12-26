package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.lectern_controller;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.redstone.link.controller.LecternControllerBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.LecternControllerBlockEntityExtension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(LecternControllerBlockEntity.class)
public abstract class LecternControllerBlockEntityMixin extends SmartBlockEntity implements LecternControllerBlockEntityExtension {

    public LecternControllerBlockEntityMixin(final TileEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    protected abstract void stopUsing(Player player);

    @Shadow
    private UUID user;
    @Unique
    private boolean sable$noDrop;

    @Inject(method = "dropController", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/World;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"), cancellable = true)
    public void sable$dropController(final BlockState state, final CallbackInfo ci) {
        if (!this.sable$noDrop) {
            return;
        }

        ci.cancel();
        final Entity entity = ((ServerWorld) this.level).getEntity(this.user);
        if (entity instanceof Player) {
            final Player player = (Player) entity;
            this.stopUsing(player);
        }
    }

    @Redirect(method = "playerInRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceToSqr(Lnet/minecraft/world/phys/Vector3d;)D"))
    private static double sable$fixDistanceCheck(final Vector3d a, final Vector3d b, @Local(argsOnly = true) final World level) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, a, b);
    }

    @Override
    public void sable$setNoDrop() {
        this.sable$noDrop = true;
    }
}
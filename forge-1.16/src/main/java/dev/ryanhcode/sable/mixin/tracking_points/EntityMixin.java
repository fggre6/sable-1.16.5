package dev.ryanhcode.sable.mixin.tracking_points;

import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow(aliases = {"func_226286_f_"}) public abstract void setPosAndOldPos(double d, double e, double f);

    @Inject(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setPosAndOldPos(DDD)V", shift = At.Shift.AFTER))
    private void sable$load(final CompoundNBT compoundTag, final CallbackInfo ci) {
        if (compoundTag.contains("LoginPoint")) {
            final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad((ServerWorld) ((Entity)(Object)this).level);
            final SubLevelTrackingPointSavedData.TakenLoginPoint point = data.take(compoundTag.getUUID("LoginPoint"), true);

            if (point != null) {
                final Vector3dc position = point.position();
                this.setPosAndOldPos(position.x(), position.y(), position.z());

                if (point.subLevelId() != null && this instanceof PlayerFreezeExtension) {
                    final PlayerFreezeExtension extension = (PlayerFreezeExtension) this;
                    extension.sable$freezeTo(point.subLevelId(), point.localAnchor().add(0.0, 0.2, 0.0));
                }

                // kick them out of vehicle
                compoundTag.remove("RootVehicle");
            }
        }
    }
}
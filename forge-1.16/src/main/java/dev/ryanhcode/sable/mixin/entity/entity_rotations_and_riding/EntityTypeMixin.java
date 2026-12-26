package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.mixinhelpers.entity.entity_riding_sub_level_vehicle.EntityRidingSubLevelVehicleHelper;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

@Mixin(EntityType.class)
public class EntityTypeMixin {

    // 1.16.5: EntityType#lambda$loadEntityRecursive$4 spawns passengers and calls Entity#startRiding.
    @Inject(method = "lambda$loadEntityRecursive$4", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;startRiding(Lnet/minecraft/entity/Entity;Z)Z"))
    private static void sable$startRidingEntity(final CompoundNBT compoundTag,
                                                final World level,
                                                final Function function,
                                                final Entity entity,
                                                final CallbackInfoReturnable<Entity> cir,
                                                @Local(ordinal = 1) final Entity newEntity) {
        final SubLevelAccess vehicleSubLevel = Sable.HELPER.getContaining(entity);

        if (vehicleSubLevel instanceof SubLevel && EntitySubLevelUtil.shouldKick(newEntity)) {
            final Vector3d pos = EntityRidingSubLevelVehicleHelper.kickRidingEntity(newEntity, (SubLevel) vehicleSubLevel);
            newEntity.setPos(pos);
        }
    }

}
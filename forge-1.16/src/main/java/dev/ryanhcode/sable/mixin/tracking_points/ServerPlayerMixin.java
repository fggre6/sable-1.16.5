package dev.ryanhcode.sable.mixin.tracking_points;

import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerMixin {

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void addAdditionalSaveData(final CompoundNBT compoundTag, final CallbackInfo ci) {
        final ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        // In 1.16.5, ServerPlayerEntity has no getLevel() method; access the level field
        // (made public by access transformer) and cast to ServerWorld.
        final World level = self.level;
        if (!(level instanceof ServerWorld)) {
            return;
        }
        final ServerWorld serverLevel = (ServerWorld) level;
        final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad(serverLevel);
        final UUID loginPointUUID = data.generateTrackingPoint(self);
        if (loginPointUUID != null) {
            compoundTag.putUUID("LoginPoint", loginPointUUID);
        }
    }

}
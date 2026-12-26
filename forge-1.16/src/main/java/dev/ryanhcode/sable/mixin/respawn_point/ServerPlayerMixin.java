package dev.ryanhcode.sable.mixin.respawn_point;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.mixinterface.respawn_point.ServerPlayerRespawnExtension;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFreezePlayerPacket;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import java.util.AbstractMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.RegistryKey;
import net.minecraft.world.World;
import foundry.veil.api.network.VeilPacketManager;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.UUID;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerMixin implements ServerPlayerRespawnExtension {

    // Use @Shadow(remap = false) with SRG field names because the refmap does not
    // generate entries for these @Shadow fields, causing "field not located" errors
    // in the obfuscated runtime environment.
    @Shadow(remap = false)
    private @Nullable BlockPos field_241138_cr_; // respawnPosition
    @Shadow(remap = false)
    private RegistryKey<World> field_241137_cq_; // respawnDimension
    @Shadow(remap = false)
    private float field_242108_cn; // respawnAngle
    @Shadow(remap = false)
    private boolean field_241139_cs_; // respawnForced
    @Unique
    @Nullable
    private UUID sable$respawnPoint = null;
    @Unique
    private AbstractMap.SimpleEntry<UUID, org.joml.Vector3d> sable$queuedFreeze = null;

    @Override
    public @Nullable UUID sable$getRespawnPoint() {
        return this.sable$respawnPoint;
    }

    @Override
    public void sable$setRespawnPoint(@Nullable final UUID respawnPoint) {
        this.sable$respawnPoint = respawnPoint;
    }

    @Inject(method = "setRespawnPosition", at = @At("HEAD"), cancellable = true)
    private void sable$setRespawnPosition(final RegistryKey<World> resourceKey, @Nullable final BlockPos blockPos, final float f, final boolean bl, final boolean sendMessage, final CallbackInfo ci) {
        // In 1.16.5, ServerPlayerEntity has no getLevel() method; access the level field
        // (made public by access transformer) and cast to ServerWorld.
        final ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        if (!(self.level instanceof ServerWorld)) {
            return;
        }
        final ServerWorld level = (ServerWorld) self.level;
        final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad(level);

        if (this.sable$respawnPoint != null) {
            data.removeTrackingPoint(this.sable$respawnPoint);
            this.sable$respawnPoint = null;
        }

        if (blockPos != null) {
            final SubLevel trackingSubLevel = (SubLevel) Sable.HELPER.getContaining(level, blockPos);

            if (trackingSubLevel instanceof ServerSubLevel) {
                final ServerSubLevel serverSubLevel = (ServerSubLevel) trackingSubLevel;
                this.sable$respawnPoint = data.generateTrackingPoint(JOMLConversion.atCenterOf(blockPos), serverSubLevel);

                if (this.sable$respawnPoint != null) {
                    final boolean theSame = blockPos.equals(this.field_241138_cr_) && resourceKey.equals(this.field_241137_cq_);
                    if (sendMessage && !theSame) {
                        ((ServerPlayerEntity)(Object)this).sendMessage(new TranslationTextComponent("block.minecraft.set_spawn"), null);
                    }

                    this.field_241138_cr_ = blockPos;
                    this.field_241137_cq_ = resourceKey;
                    this.field_242108_cn = f;
                    this.field_241139_cs_ = bl;
                    ci.cancel();
                }
            }
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void sable$addRespawnPoint(final CompoundNBT compoundTag, final CallbackInfo ci) {
        if (this.sable$respawnPoint != null) {
            compoundTag.putUUID("RespawnPoint", this.sable$respawnPoint);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void sable$readRespawnPoint(final CompoundNBT compoundTag, final CallbackInfo ci) {
        if (compoundTag.hasUUID("RespawnPoint")) {
            this.sable$respawnPoint = compoundTag.getUUID("RespawnPoint");
        }
    }

    /**
     * @author RyanH
     * @reason Respawning on sub-levels - copy sable respawn point during restoreFrom
     */
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void sable$copyRespawnPoint(final ServerPlayerEntity serverPlayer, final boolean keepEverything, final CallbackInfo ci) {
        if (serverPlayer.getRespawnPosition() != null) {
            this.sable$respawnPoint = ((ServerPlayerRespawnExtension) serverPlayer).sable$getRespawnPoint();
        } else {
            this.sable$respawnPoint = null;
        }
    }

    @Override
    public void sable$takeQueuedFreezeFrom(final ServerPlayerEntity oldPlayer) {
        final ServerPlayerRespawnExtension extension = (ServerPlayerRespawnExtension) oldPlayer;
        final AbstractMap.SimpleEntry<UUID, org.joml.Vector3d> queuedFreeze = extension.sable$getQueuedFreeze();

        if (queuedFreeze != null) {
            ((PlayerFreezeExtension) this).sable$freezeTo(queuedFreeze.getKey(), queuedFreeze.getValue());
            VeilPacketManager.player((ServerPlayerEntity)(Object)this).sendPacket(new ClientboundFreezePlayerPacket(queuedFreeze.getKey(), queuedFreeze.getValue()));
        }
    }

    @Override
    public @Nullable AbstractMap.SimpleEntry<UUID, org.joml.Vector3d> sable$getQueuedFreeze() {
        return this.sable$queuedFreeze;
    }

    @Override
    public void sable$setQueuedFreeze(@Nullable final AbstractMap.SimpleEntry<UUID, org.joml.Vector3d> queuedFreeze) {
        this.sable$queuedFreeze = queuedFreeze;
    }

    // TODO: 1.16.5 - findRespawnPositionAndUseSpawnBlock is a static method on PlayerEntity, not an instance method on ServerPlayerEntity.
    // The @Redirect approach below needs to be restructured to intercept the call from PlayerList.respawnPlayer instead.
    // Kept for reference - this logic needs to be moved to a PlayerList mixin.
    /*
    @Redirect(method = "findRespawnPositionAndUseSpawnBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/ServerPlayerEntity;findRespawnPositionAndUseSpawnBlock(Lnet/minecraft/world/server/ServerWorld;Lnet/minecraft/util/math/BlockPos;FZZ)Ljava/util/Optional;"))
    private Optional<net.minecraft.util.math.vector.Vector3d> sable$findRespawnPosition(final ServerWorld level, final BlockPos blockPos, final float f1, final boolean b1, final boolean b2) {
        final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad(level);

        if (this.sable$respawnPoint != null) {
            final SubLevelTrackingPointSavedData.TakenLoginPoint point = data.take(this.sable$respawnPoint, false);

            if (point == null) {
                this.sable$respawnPoint = null;
                return Optional.empty();
            }

            if (point.subLevelId() != null) {
                this.sable$queuedFreeze = new AbstractMap.SimpleEntry<>(point.subLevelId(), point.localAnchor());
            }

            return Optional.of(JOMLConversion.toMojang(point.position()));
        }

        return net.minecraft.entity.player.PlayerEntity.findRespawnPositionAndUseSpawnBlock(level, blockPos, f1, b1, b2);
    }
    */
}
package dev.ryanhcode.sable.mixin.plot;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.companion.math.Pose3d;
import net.minecraft.network.IPacket;
import net.minecraft.util.RegistryKey;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.management.PlayerList;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PlayerList.class)
public class PlayerListMixin {

    @Shadow(remap = false)
    @Final
    private List<ServerPlayerEntity> field_72404_b; // players

    @Inject(method = "broadcast(Lnet/minecraft/entity/player/PlayerEntity;DDDDLnet/minecraft/util/RegistryKey;Lnet/minecraft/network/IPacket;)V", at = @At("HEAD"), cancellable = true)
    public void sable$broadcast(@Nullable final PlayerEntity player, final double x, final double y, final double z, final double maxDistance, final RegistryKey<World> resourceKey, final IPacket<?> packet, final CallbackInfo ci) {
        for (final ServerPlayerEntity value : this.field_72404_b) {
            final World level = value.level;
            if (value != player && level.dimension() == resourceKey) {
                double dist = sable$distanceSquaredWithSubLevels(level, value.position(), x, y, z);

                if (dist < maxDistance * maxDistance) {
                    value.connection.send(packet);
                }
            }
        }

        ci.cancel();
    }

    private static double sable$distanceSquaredWithSubLevels(final World level, final Vector3d playerPos, final double x, final double y, final double z) {
        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return playerPos.distanceToSqr(x, y, z);
        }

        double closestDist = playerPos.distanceToSqr(x, y, z);

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            final Pose3d pose = subLevel.logicalPose();
            if (pose == null) continue;

            final Vector3d subLevelPos = new Vector3d(pose.position().x(), pose.position().y(), pose.position().z());

            final double distToSubLevel = playerPos.distanceToSqr(subLevelPos);
            final double distFromPacketToSubLevel = subLevelPos.distanceToSqr(x, y, z);

            if (distToSubLevel + distFromPacketToSubLevel < closestDist) {
                closestDist = distToSubLevel + distFromPacketToSubLevel;
            }
        }

        return closestDist;
    }
}

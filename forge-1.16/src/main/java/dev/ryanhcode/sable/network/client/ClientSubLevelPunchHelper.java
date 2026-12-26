package dev.ryanhcode.sable.network.client;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.index.SableAttributes;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.network.packets.tcp.ServerboundPunchSubLevelPacket;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;

public class ClientSubLevelPunchHelper {
    public static void clientTryPunch(final BlockRayTraceResult hitResult, final World level, final boolean testCreativeBreaking) {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientPlayerEntity player = minecraft.player;
        if (player == null) {
            return;
        }
        if (player.blockActionRestricted(level, hitResult.getBlockPos(), minecraft.gameMode.getPlayerMode()) ||
                player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem())) {
            return;
        }

        if (player.isCreative() && testCreativeBreaking) {
            final BlockState blockState = minecraft.level.getBlockState(hitResult.getBlockPos());

            if (player.getMainHandItem().getItem().canAttackBlock(blockState, minecraft.level, hitResult.getBlockPos(), player)) {
                return;
            }
        }

        final org.joml.Vector3d hitPosition = JOMLConversion.toJOML(hitResult.getLocation());
        // 1.16.5: Entity.getLook(float) doesn't exist; use getViewVector(float)
        final org.joml.Vector3d hitDirection = JOMLConversion.toJOML(player.getViewVector(1.0F));

        // Sable.HELPER.getContaining() returns SubLevelAccess at compile time; cast to SubLevel
        final SubLevel targetSubLevel = (SubLevel) Sable.HELPER.getContaining(level, hitPosition);
        final SubLevel trackingSubLevel = ((EntityMovementExtension)player).sable$getTrackingSubLevel();

        if (targetSubLevel == trackingSubLevel) {
            return;
        }

        if (targetSubLevel != null) {
            targetSubLevel.lastPose().transformPosition(hitPosition);
            hitPosition.sub(targetSubLevel.lastPose().position());
        }

        if (trackingSubLevel != null) {
            trackingSubLevel.lastPose().transformNormalInverse(hitDirection);
        }

        final int customCooldown = SableAttributes.getPushCooldownTicks(player);
        if (customCooldown > 0) {
            player.getCooldowns().addCooldown(player.getMainHandItem().getItem(), customCooldown);
        }

        // 1.16.5: Client sends to server via sendToServer, not VeilPacketManager.player()
        dev.ryanhcode.sable.network.tcp.SableTCPPackets.MANAGER.sendToServer(new ServerboundPunchSubLevelPacket(
                hitResult.getBlockPos(), hitPosition, hitDirection
        ));
    }
}
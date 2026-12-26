package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.network.play.server.SPlayerPositionLookPacket;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.play.ServerPlayNetHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerMixin extends PlayerEntity {

    @Shadow public ServerPlayNetHandler connection;

    public ServerPlayerMixin(final World level, final BlockPos blockPos, final float f, final GameProfile gameProfile) {
        super(level, blockPos, f, gameProfile);
    }

    @WrapOperation(method = "startRiding", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/play/ServerPlayNetHandler;teleport(DDDFF)V"))
    private void sable$adjustTeleportPacket(final ServerPlayNetHandler instance, final double x, final double y, final double z, final float rot1, final float rot2, final Operation<Void> original) {
        final Entity vehicle = this.getVehicle();

        if (vehicle == null) {
            original.call(instance, x, y, z, rot1, rot2);
            return;
        }

        final SubLevel containingSubLevel = Sable.HELPER.getContaining(vehicle);

        if (containingSubLevel == null) {
            original.call(instance, x, y, z, rot1, rot2);
            return;
        }

        this.absMoveTo(x, y, z, rot1, rot2);
        final Vector3d pos = containingSubLevel.logicalPose().transformPositionInverse(this.position());
        this.connection.send(new SPlayerPositionLookPacket(pos.x, pos.y, pos.z, rot1, rot2, Set.of(), -1));
    }
}
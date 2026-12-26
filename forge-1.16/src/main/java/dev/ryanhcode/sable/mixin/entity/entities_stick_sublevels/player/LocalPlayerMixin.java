package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.player;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class LocalPlayerMixin extends Entity {

    @Unique
    private Vector3d sable$oldPos;

    public LocalPlayerMixin(final EntityType<?> pEntityType, final World pLevel) {
        super(pEntityType, pLevel);
    }

    @Inject(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/player/ClientPlayerEntity;getX()D", ordinal = 0, shift = At.Shift.BEFORE))
    private void sable$preSendPosition(final CallbackInfo ci) {
        this.sable$oldPos = null;

        final SubLevel trackingSubLevel = (SubLevel) Sable.HELPER.getTrackingSubLevel(this);
        if (trackingSubLevel != null && !trackingSubLevel.isRemoved()) {
            final Vector3d pos = this.position();
            this.sable$oldPos = new Vector3d(pos.x, pos.y, pos.z);

            final org.joml.Vector3d localPosition = trackingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(pos));
            ((EntityMovementExtension) this).sable$setPosField(JOMLConversion.toMojang(localPosition));
        }
    }

    @Inject(method = "sendPosition", at = @At(value = "RETURN"))
    private void sable$postSendPosition(final CallbackInfo ci) {
        if (this.sable$oldPos != null) {
            ((EntityMovementExtension) this).sable$setPosField(this.sable$oldPos);
            this.sable$oldPos = null;
        }
    }
}
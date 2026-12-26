package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.packet_mixin.PacketActuallyInSubLevelExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.TrackedEntity;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * If an entity is currently tracking / standing on a {@link SubLevel}, network the position local to that data
 */
@Mixin(TrackedEntity.class)
public class ServerEntityMixin {

    @Shadow(aliases = {"field_219461_c"})
    @Final
    private Entity entity;

    @Shadow(aliases = {"field_219460_b"}) @Final private ServerWorld level;
    @Unique
    private Vector3d sable$oldPos = null;

    @Inject(method = "sendChanges", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;position()Lnet/minecraft/util/math/vector/Vector3d;", shift = At.Shift.BEFORE))
    private void sable$pre(final CallbackInfo ci, @Share("actuallyInSubLevel") final LocalBooleanRef actuallyInSubLevel) {
        // TODO: Finish for non living entities
        this.sable$oldPos = null;

        final SubLevel containingSubLevel = (SubLevel) Sable.HELPER.getContaining(this.entity);

        if (containingSubLevel != null) {
           actuallyInSubLevel.set(true);
        }

        final SubLevel trackingSubLevel = (SubLevel) Sable.HELPER.getTrackingSubLevel(this.entity);

        Vector3d pos = this.entity.position();
        if (trackingSubLevel != null) {
            this.sable$oldPos = new Vector3d(pos.x, pos.y, pos.z);
            final org.joml.Vector3d jomlPos = trackingSubLevel.lastPose().transformPositionInverse(JOMLConversion.toJOML(pos));

            ((EntityMovementExtension) this.entity).sable$setPosField(JOMLConversion.toMojang(jomlPos));
        }
    }

    @Inject(method = "sendChanges", at = @At(value = "RETURN"))
    private void sable$postTransform(final CallbackInfo ci) {
        if (this.sable$oldPos != null) {
            ((EntityMovementExtension) this.entity).sable$setPosField(this.sable$oldPos);
            this.sable$oldPos = null;
        }
    }

    @WrapOperation(method = "sendChanges", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void sable$sendChanges(final Consumer<?> instance, final Object t, final Operation<Void> original, @Share("actuallyInSubLevel") final LocalBooleanRef actuallyInSubLevel) {
        if (actuallyInSubLevel.get() && t instanceof PacketActuallyInSubLevelExtension) {
            final PacketActuallyInSubLevelExtension extension = (PacketActuallyInSubLevelExtension) t;
            extension.sable$setActuallyInSubLevel(true);
        }
        original.call(instance, t);
    }
}
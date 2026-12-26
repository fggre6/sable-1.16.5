package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.effects;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.util.SoundEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class LocalPlayerMixin extends Entity {

    public LocalPlayerMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
    private void sable$playSound(final SoundEvent soundEvent, final float f, final float g, final CallbackInfo ci) {
        if (EntitySubLevelUtil.hasCustomEntityOrientation(this)) {
            final org.joml.Vector3d feet = Sable.HELPER.getFeetPos(this, 0.0f);
            this.level.playSound(null, feet.x, feet.y, feet.z, soundEvent, this.getSoundSource(), f, g);
            ci.cancel();
        }
    }
}
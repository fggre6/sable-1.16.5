package dev.ryanhcode.sable.mixin.explosion;

import net.minecraft.world.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
public class ExplosionMixin {

    @Inject(method = "explode", at = @At("HEAD"))
    private void sable$preExplode(final CallbackInfo ci) {
    }
}

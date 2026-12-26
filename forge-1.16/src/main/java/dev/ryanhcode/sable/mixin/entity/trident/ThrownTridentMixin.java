package dev.ryanhcode.sable.mixin.entity.trident;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TridentEntity.class)
public abstract class ThrownTridentMixin extends Entity {
    public ThrownTridentMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @Inject(method = "tick", at= @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/TridentEntity;setNoPhysics(Z)V"))
    private void sable$startReturning(final CallbackInfo ci) {
        final SubLevelAccess subLevel = (SubLevelAccess) Sable.HELPER.getContaining(this);

        if (subLevel != null) {
            EntitySubLevelUtil.kickEntity(subLevel, this);
        }
    }
}
package dev.ryanhcode.sable.mixin.entity.tnt_jumps;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TNTEntity.class)
public abstract class PrimedTntMixin extends Entity {

    public PrimedTntMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @Inject(method = "<init>(Lnet/minecraft/world/World;DDDLnet/minecraft/entity/LivingEntity;)V", at = @At("TAIL"))
    private void sable$setTntJump(final World level, final double d, final double e, final double f, final LivingEntity livingEntity, final CallbackInfo ci) {
        final SubLevelAccess subLevel = (SubLevelAccess) Sable.HELPER.getContaining(level, this.blockPosition());

        if (subLevel != null) {
            this.setDeltaMovement(JOMLConversion.toMojang(subLevel.logicalPose().transformNormalInverse(JOMLConversion.toJOML(this.getDeltaMovement()))));
        }
    }

}
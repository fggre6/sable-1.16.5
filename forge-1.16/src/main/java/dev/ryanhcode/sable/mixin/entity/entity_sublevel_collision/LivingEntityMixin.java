package dev.ryanhcode.sable.mixin.entity.entity_sublevel_collision;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.EntityExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LivingEntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements LivingEntityMovementExtension {

    @Unique
    private final org.joml.Vector3d sable$inheritedVelocity = new org.joml.Vector3d();

    @Unique
    private final org.joml.Vector3d sable$tempPlayerVelocity = new org.joml.Vector3d();

    @Unique
    private final org.joml.Vector3d sable$tempSubLevelVelocity = new org.joml.Vector3d();

    public LivingEntityMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @Unique
    private void sable$setPos(Vector3d vec3) {
        this.setPos(vec3.x, vec3.y, vec3.z);
    }

    @Unique
    private void sable$addDeltaMovement(Vector3d vec3) {
        this.setDeltaMovement(this.getDeltaMovement().add(vec3));
    }

    @Inject(method = "travel", at = @At(value = "RETURN"))
    public void sable$beforeAnimation(final Vector3d vec3, final CallbackInfo ci) {
        final SubLevelEntityCollision.CollisionInfo info = ((EntityMovementExtension) this).sable$getCollisionInfo();

        if (info != null && info.inheritedMotion != null && !this.isSpectator()) {
            Vector3d currentPos = new Vector3d(this.getX(), this.getY(), this.getZ());
            this.sable$setPos(currentPos.add(((EntityExtension) this).sable$vanillaCollide(info.inheritedMotion)));
            this.sable$inheritedVelocity.set(info.inheritedMotion.x, info.inheritedMotion.y, info.inheritedMotion.z);
        }

        if (info != null && info.firstCollisions != null && !info.firstCollisions.isEmpty()) {
            for (final java.util.Map.Entry<SubLevel, SubLevelEntityCollision.FirstCollisionInfo> firstCollision : info.firstCollisions.entrySet()) {
                final SubLevelEntityCollision.FirstCollisionInfo collisionInfo = firstCollision.getValue();
                final SubLevel subLevel = firstCollision.getKey();

                if (!collisionInfo.horizontal() || subLevel == info.preTrackingSubLevel) {
                    continue;
                }

                this.sable$computeCollisionEffects(info, subLevel, collisionInfo);
            }
        }

        final double threshold = 0.0000001;
        if (this.sable$inheritedVelocity.lengthSquared() <= threshold) {
            this.sable$inheritedVelocity.zero();
        }

        if ((info == null || info.inheritedMotion == null) && this.sable$inheritedVelocity.lengthSquared() > threshold) {
            this.sable$applyDrag();
        }
    }

    @Unique
    private void sable$applyDrag() {
        // Access fields through inheritance from Entity (made public by access transformer)
        // reobf will remap these to SRG names at build time
        if (this.verticalCollision || this.onGround) {
            final double drag = 0.7;
            this.sable$inheritedVelocity.mul(drag, 0.0, drag);
        }

        if (this.horizontalCollision) {
            final double drag = 0.8;
            this.sable$inheritedVelocity.mul(drag, 0.6, drag);
        }

        final Entity self = (Entity) (Object) this;
        if (self instanceof PlayerEntity && ((PlayerEntity) self).abilities.flying) {
            this.sable$inheritedVelocity.mul(0.9);
        }

        if (this.wasTouchingWater) {
            this.sable$inheritedVelocity.mul(0.9);
        }

        this.sable$inheritedVelocity.mul(0.99);

        if (Math.abs(this.sable$inheritedVelocity.y) < 0.01) {
            this.sable$inheritedVelocity.y = 0.0;
        }
    }

    @Unique
    private void sable$computeCollisionEffects(final SubLevelEntityCollision.CollisionInfo info, final SubLevel collidedSubLevel, final SubLevelEntityCollision.FirstCollisionInfo collisionInfo) {
        final org.joml.Vector3d playerVelocity = JOMLConversion.toJOML(info.preDeltaMovement, this.sable$tempPlayerVelocity);
        playerVelocity.add(this.sable$inheritedVelocity);

        final World level = this.level;
        Sable.HELPER.getVelocity(level, collisionInfo.localLocation(), this.sable$tempSubLevelVelocity);
        final org.joml.Vector3d pointVelocity = this.sable$tempSubLevelVelocity.mul(1.0 / 20.0);

        final org.joml.Vector3d relativeVelocity = playerVelocity.sub(pointVelocity).negate();
        final double magnitude = collisionInfo.globalDirection().dot(relativeVelocity);

        if (magnitude > 3.0 / 20.0) {
            relativeVelocity.set(collisionInfo.globalDirection()).mul(-magnitude);

            if (collisionInfo.bouncy()) {
                final SoundEvent sound = collisionInfo.block().getSoundType().getFallSound();
                final Entity self = (Entity) (Object) this;
                final PlayerEntity player = self instanceof PlayerEntity ? (PlayerEntity) self : null;
                level.playSound(player, this.getX(), this.getY(), this.getZ(), sound, SoundCategory.BLOCKS, .75f, 1);

                this.sable$addDeltaMovement(JOMLConversion.toMojang(collisionInfo.globalDirection()).scale(relativeVelocity.length() * 0.65));

                if (Sable.HELPER.getTrackingSubLevel(self) == null) {
                    this.sable$addDeltaMovement(JOMLConversion.toMojang(pointVelocity));
                }
            } else {
                final float damageAmount = (float) (magnitude * 12.0 - 8.0);

                if (damageAmount > 0.0) {
                    this.hurt(DamageSource.FLY_INTO_WALL, damageAmount);
                }
            }
        }
    }

    @Override
    public org.joml.Vector3d sable$getInheritedVelocity() {
        return this.sable$inheritedVelocity;
    }
}

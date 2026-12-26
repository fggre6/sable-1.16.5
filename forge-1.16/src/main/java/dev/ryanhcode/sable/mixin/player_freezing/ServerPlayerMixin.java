package dev.ryanhcode.sable.mixin.player_freezing;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerMixin extends PlayerEntity implements PlayerFreezeExtension {

    public ServerPlayerMixin(final World level, final BlockPos blockPos, final float f, final GameProfile gameProfile) {
        super(level, blockPos, f, gameProfile);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void setSable$frozenToSubLevel(final CallbackInfo ci) {
        this.sable$kick();
    }

    @Unique
    private void sable$kick() {
        final UUID uuid = this.sable$getFrozenToSubLevel();
        if (uuid != null) {
            final SubLevelContainer container = SubLevelContainer.getContainer(this.level);

            if (container != null) {
                final SubLevel subLevel = container.getSubLevel(uuid);

                if (subLevel != null) {
                    ((EntityMovementExtension) this).sable$setTrackingSubLevel(subLevel);
                    this.sable$teleport();
                    this.sable$freezeTo(null, null);
                }
            }
        }
    }

}
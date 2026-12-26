package dev.ryanhcode.sable.mixin.player_freezing;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

@Mixin(ClientPlayerEntity.class)
public abstract class LocalPlayerMixin extends PlayerEntity implements PlayerFreezeExtension {

    public LocalPlayerMixin(final World level, final BlockPos blockPos, final float f, final GameProfile gameProfile) {
        super(level, blockPos, f, gameProfile);
    }

    // 1.16.5: ClientPlayerEntity.tick() calls World.hasChunkAt(BlockPos) (IWorldReader default method),
    // not Level.hasChunkAt(int, int) as in 1.20+.
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;hasChunkAt(Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean sable$freezeTicking(final World instance, final BlockPos pos) {
        this.sable$tickStopFreezing();

        final UUID uuid = this.sable$getFrozenToSubLevel();

        if (uuid != null) {
            final SubLevelContainer container = SubLevelContainer.getContainer(this.level);

            if (container != null) {
                final ClientSubLevel subLevel = (ClientSubLevel) container.getSubLevel(uuid);

                if (subLevel == null || !subLevel.isFinalized()) {
                    return false;
                }

                this.sable$teleport();
                this.sable$freezeTo(null, null);
            }
        }

        return instance.hasChunkAt(pos);
    }
}
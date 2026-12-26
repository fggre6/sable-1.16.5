package dev.ryanhcode.sable.mixin.entity.entity_aabb_lookup;

import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Wraps the client and server level {@code LevelEntityGetterAdapter} in a {@code SubLevelInclusiveLevelEntityGetter}
 *
 * 1.16.5 port: Disabled. {@code LevelEntityGetter} and the no-arg {@code getEntities()} method
 * do not exist in 1.16.5 (introduced in 1.17+). The {@code SubLevelInclusiveLevelEntityGetter}
 * infrastructure depends on this interface and cannot be ported without creating new files.
 */
@Mixin(ServerWorld.class)
public class ServerLevelMixin {

    // 1.16.5: LevelEntityGetter<Entity> and the no-arg getEntities() do not exist on ServerWorld.
    // @Inject(method = "getEntities()Lnet/minecraft/world/level/entity/LevelEntityGetter;", at = @At("RETURN"), cancellable = true)
    // private void sable$postGetEntities(final CallbackInfoReturnable<LevelEntityGetter<Entity>> cir) {
    //     cir.setReturnValue(new SubLevelInclusiveLevelEntityGetter<>((World) (Object) this, cir.getReturnValue()));
    // }
}

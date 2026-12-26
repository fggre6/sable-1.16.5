package dev.ryanhcode.sable.mixin.entity.entity_tracking;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public class TrackedEntityMixin {

    @Redirect(method = "updatePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vector3d;"))
    private Vector3d sable$trackSubLevelEntities(final Entity instance) {
        final Vector3d pos = instance.position();
        final SubLevel subLevel = Sable.HELPER.getContaining(instance.level(), pos);

        if (subLevel != null) {
            return subLevel.logicalPose().transformPosition(pos);
        } else {
            return instance.position();
        }
    }
}
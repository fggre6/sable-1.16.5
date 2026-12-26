package dev.ryanhcode.sable.mixin.entity.entity_tracking;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.world.TrackedEntity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TrackedEntity.class)
public class TrackedEntityMixin {

    @Redirect(method = "sendChanges", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;position()Lnet/minecraft/util/math/vector/Vector3d;"))
    private Vector3d sable$trackSubLevelEntities(final Entity instance) {
        final Vector3d pos = instance.position();
        final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(instance.level, pos);

        if (subLevel != null) {
            return JOMLConversion.toMojang(subLevel.logicalPose().transformPosition(JOMLConversion.toJOML(pos)));
        } else {
            return pos;
        }
    }
}

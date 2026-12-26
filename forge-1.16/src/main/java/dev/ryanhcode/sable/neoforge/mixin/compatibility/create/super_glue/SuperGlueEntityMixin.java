package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.super_glue;

import com.google.common.collect.Lists;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import dev.ryanhcode.sable.util.SubLevelInclusiveLevelEntityGetter;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.EntityTypeTest;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(value = SuperGlueEntity.class, remap = false)
public class SuperGlueEntityMixin {

    @Redirect(method = "collectCropped", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/World;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AxisAlignedBB;)Ljava/util/List;"))
    private static List sable$collectGlueEntities(final World instance, final Class aClass, final AxisAlignedBB aabb) {
        if (((IWorld) instance).invokeGetEntities() instanceof SubLevelInclusiveLevelEntityGetter<Entity>) {
            final SubLevelInclusiveLevelEntityGetter getter = (SubLevelInclusiveLevelEntityGetter) ((IWorld) instance).invokeGetEntities();
            final List<Entity> list = Lists.newArrayList();
            getter.getIgnoringSubLevels(EntityTypeTest.forClass(aClass), aabb, (entity) -> {
                list.add(entity);
                return AbortableIterationConsumer.Continuation.CONTINUE;
            });
            return list;
        }

        return instance.getEntitiesOfClass(aClass, aabb);
    }

}
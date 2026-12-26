package dev.ryanhcode.sable.mixin.entity.entity_collision;

import dev.ryanhcode.sable.mixinterface.entity.entity_collision.EntityExtension;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.shapes.ISelectionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ISelectionContext.class)
public interface CollisionContextMixin {

    @Shadow(aliases = {"func_216377_a"})
    static ISelectionContext empty() {
        return null;
    }

    /**
     * @author Ocelot
     * @reason Use pre-allocated collision context instead
     */
    @Overwrite(aliases = {"func_216374_a"})
    static ISelectionContext of(final Entity entity) {
        return entity != null ? ((EntityExtension) entity).sable$getCollisionContext() : empty();
    }
}
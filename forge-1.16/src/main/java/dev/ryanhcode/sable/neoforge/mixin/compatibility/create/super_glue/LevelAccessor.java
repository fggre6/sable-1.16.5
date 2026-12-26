package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.super_glue;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(World.class)
public interface LevelAccessor {

    @Invoker
    Iterable<Entity> invokeGetEntities();

}

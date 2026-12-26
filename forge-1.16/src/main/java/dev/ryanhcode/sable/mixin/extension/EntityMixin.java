package dev.ryanhcode.sable.mixin.extension;

import dev.ryanhcode.sable.mixinterface.EntityExtension;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Entity.class)
public abstract class EntityMixin implements EntityExtension {

    @Shadow(aliases = {"func_213306_e"})
    protected abstract Vector3d collide(Vector3d vec3);

    @Shadow(aliases = {"func_226286_f_"})
    public abstract void setPosAndOldPos(double x, double y, double z);

    @Override
    public void sable$setPosSuperRaw(final Vector3d pos) {
        this.setPosAndOldPos(pos.x, pos.y, pos.z);
    }

    @Override
    public Vector3d sable$vanillaCollide(final Vector3d vec3) {
        return this.collide(vec3);
    }
}
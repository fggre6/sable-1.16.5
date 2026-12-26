package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.ejector;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.depot.EjectorBlock;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EjectorBlock.class)
public class EjectorBlockMixin {

    @Redirect(method = "updateEntityAfterFallOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/org.joml.Vector3d;distanceTo(Lnet/minecraft/world/phys/org.joml.Vector3d;)D"))
    public double distanceTo(final org.joml.Vector3d instance, final org.joml.Vector3d vec, @Local(argsOnly = true) final Entity entity) {
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(entity.level(), instance, vec));
    }

    @Redirect(method = "updateEntityAfterFallOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/org.joml.Vector3d;add(Lnet/minecraft/world/phys/org.joml.Vector3d;)Lnet/minecraft/world/phys/org.joml.Vector3d;"))
    public org.joml.Vector3d setPos(final org.joml.Vector3d instance, final org.joml.Vector3d vec, @Local(argsOnly = true) final Entity entity) {
        final org.joml.Vector3d projected = Sable.HELPER.projectOutOfSubLevel(entity.level(), JOMLConversion.toJOML(instance)).add(vec.x, vec.y, vec.z);
        return JOMLConversion.toMojang(projected);
    }
}
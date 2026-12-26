package dev.ryanhcode.sable.neoforge.mixin.compatibility.pmweather;

import com.llamalad7.mixinextras.sugar.Local;
import dev.protomanly.pmweather.block.entity.RadarBlockEntity;
import dev.protomanly.pmweather.render.RadarRenderer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RadarRenderer.class)
public class RadarRendererMixin {

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceTo(Lnet/minecraft/world/phys/Vector3d;)D"))
    private double sable$redirectDistanceTo(final Vector3d position, final Vector3d blockEntityPos) {
        final ClientWorld level = Minecraft.getInstance().level;
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(level, position, blockEntityPos));
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ldev/protomanly/pmweather/block/entity/RadarBlockEntity;getBlockPos()Lnet/minecraft/core/BlockPos;"))
    public BlockPos sable$render(final RadarBlockEntity instance) {
        final Vector3d globalPos = Sable.HELPER.projectOutOfSubLevel(instance.getLevel(), instance.getBlockPos().getCenter());
        return BlockPos.containing(globalPos);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;multiply(DDD)Lnet/minecraft/world/phys/Vector3d;", ordinal = 0))
    public Vector3d sable$renderWorldPos(final Vector3d instance, final double x, final double y, final double z, @Local final RadarBlockEntity blockEntity) {
        final SubLevel subLevel = Sable.HELPER.getContaining(blockEntity);

        if (subLevel == null) {
            return instance.multiply(x, y, z);
        }

        final Vector3d globalDir = subLevel.logicalPose().transformNormal(new Vector3d(instance.x, 0, instance.z));

        return new Vector3d(globalDir.x, 0.0, globalDir.z).multiply(x, y, z);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector2f;normalized()Lnet/minecraft/world/phys/Vector2f;", ordinal = 0))
    public Vector2f sable$renderWind(final Vector2f instance, @Local final RadarBlockEntity blockEntity) {
        final SubLevel subLevel = Sable.HELPER.getContaining(blockEntity);

        if (subLevel == null) {
            return instance.normalized();
        }

        final Vector3d globalDir = subLevel.logicalPose().transformNormal(new Vector3d(instance.x, 0.0, instance.y));

        return new Vector2f((float) globalDir.x, (float) globalDir.z).normalized();
    }

}
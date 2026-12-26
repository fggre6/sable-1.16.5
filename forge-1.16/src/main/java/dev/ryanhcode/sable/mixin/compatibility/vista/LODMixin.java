package dev.ryanhcode.sable.mixin.compatibility.vista;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.mehvahdjukaar.moonlight.api.client.util.LOD;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LOD.class)
public class LODMixin {

    @Unique
    private static final org.joml.Vector3d sable$direction = new org.joml.Vector3d();

    @Shadow
    @Final
    @Mutable
    private org.joml.Vector3d objCenter;

    @Shadow
    @Final
    @Mutable
    private double distSq;

    @Shadow
    @Final
    private org.joml.Vector3d cameraPosition;

    @Unique
    private org.joml.Vector3d sable$localPos = null;

    @WrapMethod(method = "isPlaneCulled(Lnet/minecraft/world/phys/org.joml.Vector3d;Lnet/minecraft/world/phys/org.joml.Vector3d;FF)Z")
    private boolean sable$isPlaneCulled(org.joml.Vector3d planeNormal, org.joml.Vector3d offset, final float discRadius, final float cosTolerance, final Operation<Boolean> original) {
        final ClientSubLevel clientSubLevel = Sable.HELPER.getContainingClient(this.sable$localPos);

        if (clientSubLevel != null) {
            planeNormal = clientSubLevel.renderPose().transformNormal(planeNormal);

            if (offset != null)
                offset = clientSubLevel.renderPose().transformNormal(offset);
        }

        return original.call(planeNormal, offset, discRadius, cosTolerance);
    }

    @Inject(method = "<init>(Lnet/minecraft/client/Camera;Lnet/minecraft/world/phys/org.joml.Vector3d;)V", at = @At("TAIL"))
    private void sable$init(final Camera camera, final org.joml.Vector3d objCenter, final CallbackInfo ci) {
        final ClientWorld level = Minecraft.getInstance().level;
        this.sable$localPos = objCenter;
        this.objCenter = Sable.HELPER.projectOutOfSubLevel(level, objCenter);
        this.distSq = LOD.isScoping() ? (double) 1.0F : Sable.HELPER.distanceSquaredWithSubLevels(level, this.cameraPosition, objCenter);
    }
}
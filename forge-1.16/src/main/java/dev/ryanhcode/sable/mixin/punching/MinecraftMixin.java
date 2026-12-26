package dev.ryanhcode.sable.mixin.punching;

import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    // Use @Shadow(remap = false) with SRG names because the refmap does not
    // generate entries for these fields, causing "not located" errors at runtime.
    @Shadow(remap = false)
    @Nullable
    public ClientPlayerEntity field_71439_g; // player

    @Shadow(remap = false)
    @Nullable
    public ClientWorld field_71441_e; // level

    @Inject(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/player/ClientPlayerEntity;resetAttackStrengthTicker()V"))
    private void tryPaddling(final CallbackInfo ci) {
        if (this.field_71439_g == null || this.field_71441_e == null) {
            return;
        }

        final Vector3d eyePos = this.field_71439_g.getEyePosition(1.0F);
        final Vector3d lookVec = this.field_71439_g.getLookAngle();
        final double reach = 5.0D;
        final Vector3d endPos = eyePos.add(lookVec.x * reach, lookVec.y * reach, lookVec.z * reach);
        final BlockRayTraceResult hitResult = this.field_71441_e.clip(new RayTraceContext(eyePos, endPos, RayTraceContext.BlockMode.OUTLINE, RayTraceContext.FluidMode.ANY, this.field_71439_g));

        if (hitResult.getType() == RayTraceResult.Type.BLOCK) {
            final FluidState state = this.field_71441_e.getFluidState(hitResult.getBlockPos());
            if (!state.isEmpty()) {
                // ClientSubLevelPunchHelper.clientTryPunch(hitResult, this.level, false);
            }
        }
    }
}

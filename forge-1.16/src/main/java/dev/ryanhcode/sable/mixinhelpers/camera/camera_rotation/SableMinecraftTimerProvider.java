package dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation;

import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * Exposes the 1.16.5 {@code Minecraft.timer.partialTick} field to camera mixins,
 * replacing the 1.20+ {@code Minecraft#getTimer().getGameTimeDeltaPartialTick(boolean)} API.
 * Implemented by {@code mixin/camera/new_camera_types/MinecraftMixin}.
 */
public interface SableMinecraftTimerProvider {

    float sable$getPartialTick();

    /**
     * Safe accessor: returns 0.0f if the Minecraft mixin is not applied
     * (e.g. on a dedicated server) or the client instance is not initialized.
     */
    static float getPartialTick(@Nullable final Minecraft minecraft) {
        if (minecraft instanceof SableMinecraftTimerProvider) {
            return ((SableMinecraftTimerProvider) minecraft).sable$getPartialTick();
        }
        return 0.0f;
    }
}

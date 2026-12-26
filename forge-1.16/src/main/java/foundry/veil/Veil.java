package foundry.veil;

import dev.ryanhcode.sable.platform.ForgeVeilPlatform;
import net.minecraft.util.ResourceLocation;

/**
 * Veil shim for 1.16.5 Forge - provides platform detection.
 */
public class Veil {

    private static final ForgeVeilPlatform PLATFORM = new ForgeVeilPlatform();

    public static ForgeVeilPlatform platform() {
        return PLATFORM;
    }

    public static ResourceLocation veilPath(String path) {
        return new ResourceLocation("veil", path);
    }
}
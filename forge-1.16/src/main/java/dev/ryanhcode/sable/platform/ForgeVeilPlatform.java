package dev.ryanhcode.sable.platform;

import net.minecraftforge.fml.loading.FMLLoader;

/**
 * Forge 1.16.5 implementation of Veil platform interface.
 */
public class ForgeVeilPlatform {

    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    public boolean isModLoaded(String modId) {
        return FMLLoader.getLoadingModList().getModFileById(modId) != null;
    }
}
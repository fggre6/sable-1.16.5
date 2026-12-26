package foundry.veil.api.compat;

import net.minecraftforge.fml.loading.FMLLoader;

/**
 * Veil shim - Sodium compatibility detection for 1.16.5.
 * Sodium doesn't exist for 1.16.5 Forge (Embeddium is the equivalent).
 */
public class SodiumCompat {

    public static boolean isLoaded() {
        return FMLLoader.getLoadingModList().getModFileById("embeddium") != null ||
               FMLLoader.getLoadingModList().getModFileById("rubidium") != null;
    }
}
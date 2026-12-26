package foundry.veil.api.compat;

import net.minecraftforge.fml.loading.FMLLoader;

/**
 * Veil shim - Iris compatibility detection for 1.16.5.
 */
public class IrisCompat {

    public static boolean isLoaded() {
        return FMLLoader.getLoadingModList().getModFileById("iris") != null ||
               FMLLoader.getLoadingModList().getModFileById("oculus") != null;
    }
}
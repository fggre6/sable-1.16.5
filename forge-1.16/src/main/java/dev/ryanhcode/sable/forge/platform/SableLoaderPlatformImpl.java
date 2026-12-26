package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SableLoaderPlatform;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

public class SableLoaderPlatformImpl implements SableLoaderPlatform {

	@Override
	public String getModVersion(final String modId) {
		return LoadingModList.get().getModFileById(modId).getMods().get(0).getVersion().toString();
	}

	@Override
	@Nullable
	public Path getGameDirectory() {
		return FMLPaths.GAMEDIR.get();
	}
}

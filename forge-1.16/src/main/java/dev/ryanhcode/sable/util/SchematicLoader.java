package dev.ryanhcode.sable.util;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.resources.IResource;
import net.minecraft.resources.IResourceManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.gen.feature.template.Template;
import net.minecraft.world.server.ServerWorld;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Handles loading schematics (Ported to Minecraft 1.16.5 Forge / MCP mappings).
 */
public class SchematicLoader {

    public static @Nullable Template loadSchematic(final ServerWorld level, final ResourceLocation location) {
        final String namespace = location.getNamespace();
        final String path = "schematics/" + location.getPath() + ".nbt";
        final ResourceLocation resourceLocation = new ResourceLocation(namespace, path);

        // Forge 1.16.5 exposes the server's IResourceManager via DataPackRegistries.
        final IResourceManager resourceManager = level.getServer().getDataPackRegistries().getResourceManager();
        final IResource resource;
        try {
            resource = resourceManager.getResource(resourceLocation);
        } catch (final IOException e) {
            return null;
        }
        if (resource == null) {
            return null;
        }

        try (final InputStream stream = resource.getInputStream()) {
            final CompoundNBT nbt = CompressedStreamTools.readCompressed(stream);
            final Template template = new Template();
            template.load(nbt);
            return template;
        } catch (final IOException e) {
            return null;
        }
    }

    public static CompletableFuture<Set<ResourceLocation>> getSchematics(final MinecraftServer server) {
        return CompletableFuture.supplyAsync(() -> {
            final IResourceManager resourceManager = server.getDataPackRegistries().getResourceManager();
            final Set<ResourceLocation> schematics = new HashSet<>();
            resourceManager.listResources("schematics", path -> path.getPath().endsWith(".nbt"))
                    .forEach(schematics::add);
            return schematics;
        }, server.getBackgroundTaskExecutor());
    }

}

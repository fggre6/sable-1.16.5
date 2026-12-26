package dev.ryanhcode.sable.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer;
import dev.ryanhcode.sable.sublevel.storage.holding.SavedSubLevelPointer;
import dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunk;
import dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunkMap;
import dev.ryanhcode.sable.sublevel.storage.region.SubLevelRegionFile;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelStorage;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.util.text.*;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.io.File;
import java.util.Formatter;
import java.util.Locale;

public class SableStorageCommands {

    public static void register(final LiteralArgumentBuilder<CommandSource> sableBuilder) {
        sableBuilder.then(Commands.literal("storage")
                .then(Commands.literal("find_all_sub_levels")
                        .executes(ctx -> {
                            final ServerWorld level = ctx.getSource().getLevel();
                            final ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(level);
                            final SubLevelHoldingChunkMap holdingChunkMap = container.getHoldingChunkMap();
                            final SubLevelStorage storage = holdingChunkMap.getStorage();
                            final CommandSource source = ctx.getSource();

                            final File[] regionFiles = storage.getFolder().toFile().listFiles((dir, name) -> name.endsWith(SubLevelRegionFile.FILE_EXTENSION));

                            if (regionFiles != null) {
                                for (final File regionFile : regionFiles) {
                                    final String fileName = regionFile.getName();
                                    final String withoutExtension = fileName.substring(0, fileName.length() - SubLevelRegionFile.FILE_EXTENSION.length());
                                    final String[] parts = withoutExtension.split("\\.");
                                    if (parts.length != 3) continue;

                                    final int regionX, regionZ;
                                    try {
                                        regionX = Integer.parseInt(parts[1]);
                                        regionZ = Integer.parseInt(parts[2]);
                                    } catch (final NumberFormatException e) {
                                        continue;
                                    }

                                    for (int localX = 0; localX < SubLevelRegionFile.SIDE_LENGTH; localX++) {
                                        for (int localZ = 0; localZ < SubLevelRegionFile.SIDE_LENGTH; localZ++) {
                                            final ChunkPos chunkPos = new ChunkPos(
                                                    regionX * SubLevelRegionFile.SIDE_LENGTH + localX,
                                                    regionZ * SubLevelRegionFile.SIDE_LENGTH + localZ
                                            );

                                            final SubLevelHoldingChunk holdingChunk = storage.attemptLoadHoldingChunk(chunkPos);
                                            if (holdingChunk == null) continue;

                                            for (final SavedSubLevelPointer pointer : holdingChunk.getSubLevelPointers()) {
                                                final SubLevelData data = storage.attemptLoadSubLevel(chunkPos, pointer);
                                                logFoundSubLevel(pointer, data, chunkPos, source, level);
                                            }
                                        }
                                    }
                                }
                            }
                            return 1;
                        }))
                .then(Commands.literal("find")
                        .then(Commands.argument("name", StringArgumentType.string())
                        .executes(ctx -> {
                            final ServerWorld level = ctx.getSource().getLevel();
                            final ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(level);
                            final SubLevelHoldingChunkMap holdingChunkMap = container.getHoldingChunkMap();
                            final SubLevelStorage storage = holdingChunkMap.getStorage();
                            final CommandSource source = ctx.getSource();
                            final String nameArgument = StringArgumentType.getString(ctx, "name");

                            final File[] regionFiles = storage.getFolder().toFile().listFiles((dir, name) -> name.endsWith(SubLevelRegionFile.FILE_EXTENSION));

                            if (regionFiles != null) {
                                for (final File regionFile : regionFiles) {
                                    final String fileName = regionFile.getName();
                                    final String withoutExtension = fileName.substring(0, fileName.length() - SubLevelRegionFile.FILE_EXTENSION.length());
                                    final String[] parts = withoutExtension.split("\\.");
                                    if (parts.length != 3) continue;

                                    final int regionX, regionZ;
                                    try {
                                        regionX = Integer.parseInt(parts[1]);
                                        regionZ = Integer.parseInt(parts[2]);
                                    } catch (final NumberFormatException e) {
                                        continue;
                                    }

                                    for (int localX = 0; localX < SubLevelRegionFile.SIDE_LENGTH; localX++) {
                                        for (int localZ = 0; localZ < SubLevelRegionFile.SIDE_LENGTH; localZ++) {
                                            final ChunkPos chunkPos = new ChunkPos(
                                                    regionX * SubLevelRegionFile.SIDE_LENGTH + localX,
                                                    regionZ * SubLevelRegionFile.SIDE_LENGTH + localZ
                                            );

                                            final SubLevelHoldingChunk holdingChunk = storage.attemptLoadHoldingChunk(chunkPos);
                                            if (holdingChunk == null) continue;

                                            for (final SavedSubLevelPointer pointer : holdingChunk.getSubLevelPointers()) {
                                                final SubLevelData data = storage.attemptLoadSubLevel(chunkPos, pointer);

                                                final String name = data.fullTag().contains("display_name")
                                                        ? data.fullTag().getString("display_name")
                                                        : data.uuid().toString();
                                                if (name != null && name.equals(nameArgument)) {
                                                    logFoundSubLevel(pointer, data, chunkPos, source, level);
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            return 1;
                        })))

        );
    }

    private static void logFoundSubLevel(final SavedSubLevelPointer pointer, final SubLevelData data, final ChunkPos chunkPos, final CommandSource source, final ServerWorld level) {
        if (data == null) return;

        final String uuid = data.uuid().toString();
        final String name = data.fullTag().contains("display_name")
                ? data.fullTag().getString("display_name")
                : uuid;
        final GlobalSavedSubLevelPointer globalPointer = new GlobalSavedSubLevelPointer(chunkPos, pointer.storageIndex(), pointer.subLevelIndex());

        final Pose3d pose = data.pose();

        final TranslationTextComponent nameComponent = new TranslationTextComponent("commands.sable.info.name", new StringTextComponent(name));
        nameComponent.setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, uuid))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new StringTextComponent(uuid)))
                .withColor(TextFormatting.GRAY));
        source.sendSuccess(nameComponent, false);

        final Vector3dc pos = pose.position();
        final ResourceLocation dimension = level.dimension().location();
        final ITextComponent fileId = new TranslationTextComponent("commands.sable.info.name.tooltip", globalPointer.toString());
        final TranslationTextComponent posComponent = new TranslationTextComponent("commands.sable.info.position", pos.x(), pos.y(), pos.z());
        posComponent.setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, new Formatter().format(Locale.ROOT, "/execute in %s run tp @s %.2f %.2f %.2f", dimension, pos.x(), pos.y(), pos.z()).toString()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, fileId)));
        source.sendSuccess(posComponent, false);

        final Vector3d size = new Vector3d(
                data.bounds().maxX() - data.bounds().minX(),
                data.bounds().maxY() - data.bounds().minY(),
                data.bounds().maxZ() - data.bounds().minZ());
        source.sendSuccess(new TranslationTextComponent("commands.sable.info.world_bounds", size.x, size.y, size.z), false);
    }
}
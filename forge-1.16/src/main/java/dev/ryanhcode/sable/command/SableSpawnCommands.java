package dev.ryanhcode.sable.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.ryanhcode.sable.api.command.SableCommandHelper;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.EmbeddedPlotLevelAccessor;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.util.SchematicLoader;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.ISuggestionProvider;
import net.minecraft.command.arguments.BlockStateArgument;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.block.Blocks;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.world.gen.feature.template.PlacementSettings;
import net.minecraft.world.gen.feature.template.Template;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;

import java.util.Collection;
import java.util.Locale;

public class SableSpawnCommands {

    private static final SuggestionProvider<CommandSource> SUGGEST_TEMPLATES = (commandContext, suggestionsBuilder) -> {
        final MinecraftServer server = commandContext.getSource().getServer();
        return SchematicLoader.getSchematics(server).thenCompose(schematics -> {
            final String remaining = suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT);
            ISuggestionProvider.filterResources(schematics, remaining, resourceLocation -> resourceLocation, resourceLocation -> {
                final String path = resourceLocation.getPath();
                suggestionsBuilder.suggest(path.substring("schematics/".length(), path.length() - ".nbt".length()));
            });
            return suggestionsBuilder.buildFuture();
        });
    };

    private static final BlockState DEFAULT_SPAWN_BLOCKSTATE = Blocks.STONE.defaultBlockState();

    /**
     * Adds the following commands:
     * <ul>
     *     <li>{@code /sable spawn jenga <height> [name]}</li>
     *     <li>{@code /sable spawn <grid|platform|sphere> <size> [block] [name]}</li>
     *     <li>{@code /sable spawn block <block> [name]}</li>
     *     <li>{@code /sable spawn clone <selector> [name]}</li>
     *     <li>{@code /sable spawn schematic <schematic>}</li>
     *     <li>{@code /sable spawn <joint_test|rope_test>}</li>
     *     <li>{@code /sable spawn <slope_test> [name]}</li>
     * </ul>
     */
    public static void register(final LiteralArgumentBuilder<CommandSource> sableBuilder) {

        sableBuilder.then(Commands.literal("spawn")
                .then(Commands.literal("jenga")
                        .then(namedSpawnFinale(Commands.argument("height", IntegerArgumentType.integer(1, 256)), SableSpawnCommands::spawnJenga)))

                .then(Commands.literal("clone")
                        .then(namedSpawnFinale(Commands.argument("sub_level", SubLevelArgumentType.singleSubLevel()), SableSpawnCommands::cloneSubLevel)))

                .then(Commands.literal("sphere")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(2, 200))
                                .executes((ctx) -> SableSpawnCommands.spawnSphere(ctx, DEFAULT_SPAWN_BLOCKSTATE, null))
                                .then(namedSpawnFinale(Commands.argument("block", BlockStateArgument.block()),
                                        (ctx, name) -> SableSpawnCommands.spawnSphere(ctx, BlockStateArgument.getBlock(ctx, "block").getState(), name)))))

                .then(Commands.literal("schematic")
                        .then(Commands.argument("name", StringArgumentType.string())
                                .suggests(SUGGEST_TEMPLATES)
                                .executes(SableSpawnCommands::executeSpawnSchematicCommand)))

                .then(Commands.literal("joint_test")
                        .executes(SableSpawnCommands::executeSpawnJointTestCommand))

                .then(namedSpawnFinale(Commands.literal("slope_test"), SableSpawnCommands::spawnSlopeTest))

                .then(Commands.literal("rope_test")
                        .executes(SableSpawnCommands::executeSpawnRopeTestCommand))

                .then(Commands.literal("grid")
                        .then(Commands.argument("sideLength", IntegerArgumentType.integer(1, 32))
                                .executes((ctx) -> SableSpawnCommands.spawnGrid(ctx, DEFAULT_SPAWN_BLOCKSTATE, null))
                                .then(namedSpawnFinale(Commands.argument("block", BlockStateArgument.block()),
                                        (ctx, name) -> SableSpawnCommands.spawnGrid(ctx, BlockStateArgument.getBlock(ctx, "block").getState(), name)))))

                .then(Commands.literal("block")
                        .executes((ctx) -> spawnBlock(ctx, DEFAULT_SPAWN_BLOCKSTATE, null))
                        .then(namedSpawnFinale(Commands.argument("block", BlockStateArgument.block()),
                                (ctx, name) -> spawnBlock(ctx, BlockStateArgument.getBlock(ctx, "block").getState(), name))))

                .then(Commands.literal("platform")
                        .then(Commands.argument("size", IntegerArgumentType.integer(1, 32))
                                .executes((ctx) -> SableSpawnCommands.spawnPlatform(ctx, DEFAULT_SPAWN_BLOCKSTATE, null))
                                .then(namedSpawnFinale(Commands.argument("block", BlockStateArgument.block()),
                                        (ctx, name) -> SableSpawnCommands.spawnPlatform(ctx, BlockStateArgument.getBlock(ctx, "block").getState(), name)))))
        );

    }

    @FunctionalInterface
    private interface NamedSpawnInvoker<S> {
        int run(CommandContext<S> ctx, @Nullable String name) throws CommandSyntaxException;
    }

    private static <T extends ArgumentBuilder<CommandSource, T>> T namedSpawnFinale(final T builder, final NamedSpawnInvoker<CommandSource> invoker) {
        builder.executes((ctx) -> invoker.run(ctx, null));
        builder.then(Commands.argument("name", StringArgumentType.string())
                        .executes((ctx) -> invoker.run(ctx, StringArgumentType.getString(ctx, "name"))));
        return builder;
    }

    /**
     * 1.16.5 port: LevelPlot#getEmbeddedLevelAccessor() is commented out in this build,
     * so construct the (available) EmbeddedPlotLevelAccessor directly.
     */
    private static EmbeddedPlotLevelAccessor accessor(final LevelPlot plot) {
        return new EmbeddedPlotLevelAccessor(plot);
    }

    private static int spawnJenga(final CommandContext<CommandSource> ctx, @Nullable final String name) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();
        final SubLevelContainer container = SableCommandHelper.requireSubLevelContainer(ctx);
        final org.joml.Vector3d pos = JOMLConversion.atCenterOf(new BlockPos(source.getPosition()));
        final int height = IntegerArgumentType.getInteger(ctx, "height");

        for (int yOffset = 0; yOffset < height; yOffset++) {
            final Direction.Axis axis = yOffset % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z;
            final Direction.Axis perpendicular = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;

            for (int index = -1; index <= 1; index++) {
                final Pose3d pose = new Pose3d();
                final org.joml.Vector3d position = pose.position();
                position.set(pos.x, pos.y, pos.z);

                if (index != 0) {
                    position.add(JOMLConversion.atLowerCornerOf(Direction.get(index == 1 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE, axis).getNormal()));
                }
                position.add(0.0, yOffset, 0.0);
                final org.joml.Vector3d positionBackup = new org.joml.Vector3d(position);

                final SubLevel subLevel = container.allocateNewSubLevel(pose);
                subLevel.setName(name);
                final LevelPlot plot = subLevel.getPlot();

                final ChunkPos center = plot.getCenterChunk();
                plot.newEmptyChunk(center);


                final EmbeddedPlotLevelAccessor plotAccessor = accessor(plot);
                plotAccessor.setBlock(BlockPos.ZERO, Blocks.SPRUCE_PLANKS.defaultBlockState(), 3, 512);
                for (int block = -1; block <= 1; block++) {
                    final BlockPos blockPos = BlockPos.ZERO.relative(Direction.get(Direction.AxisDirection.POSITIVE, perpendicular), block);

                    BlockState state = Blocks.OAK_PLANKS.defaultBlockState();

                    if (index == 0) {
                        state = Blocks.SPRUCE_PLANKS.defaultBlockState();
                    }

                    plotAccessor.setBlock(blockPos, state, 3, 512);
                }
                subLevel.logicalPose().position().set(positionBackup);
                subLevel.updateLastPose();
            }
        }

        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.success", "jenga"), false);
        return 1;
    }

    private static int cloneSubLevel(final CommandContext<CommandSource> ctx, @Nullable final String name) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();
        final ServerSubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);
        final ServerSubLevel toClone = SubLevelArgumentType.getSingleSubLevel(ctx, "sub_level");

        final BoundingBox3dc worldBounds = toClone.boundingBox();
        final double height = worldBounds.maxY() - worldBounds.minY();

        final ServerSubLevel subLevel = (ServerSubLevel) plotContainer.allocateNewSubLevel(
                new Pose3d(
                        toClone.logicalPose().position().add(0, height * 1.2 + 2, 0, new org.joml.Vector3d()),
                        new Quaterniond(), new org.joml.Vector3d(0), new org.joml.Vector3d(1)
                )
        );
        final LevelPlot sourcePlot = toClone.getPlot();
        final ServerLevelPlot plot = subLevel.getPlot();
        subLevel.updateLastPose();
        if (name != null) {
            subLevel.setName(name);
        }

        // 1.16.5: ServerLevelPlot.save()/load() are not available; copy loaded chunk blocks instead.
        final EmbeddedPlotLevelAccessor sourceAccessor = accessor(sourcePlot);
        final EmbeddedPlotLevelAccessor targetAccessor = accessor(plot);
        final ChunkPos sourceCenter = sourcePlot.getCenterChunk();
        final ChunkPos targetCenter = plot.getCenterChunk();
        final BlockPos sourceCenterBlock = sourcePlot.getCenterBlock();
        if (sourcePlot.getLoadedChunks().isEmpty()) {
            plot.newEmptyChunk(targetCenter);
        }
        for (final PlotChunkHolder holder : sourcePlot.getLoadedChunks()) {
            final int dx = holder.getPos().x - sourceCenter.x;
            final int dz = holder.getPos().z - sourceCenter.z;
            plot.newEmptyChunk(new ChunkPos(targetCenter.x + dx, targetCenter.z + dz));

            final int baseX = (holder.getPos().x << 4) - sourceCenterBlock.getX();
            final int baseZ = (holder.getPos().z << 4) - sourceCenterBlock.getZ();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = 0; y < 256; y++) {
                        final BlockPos local = new BlockPos(baseX + x, y - sourceCenterBlock.getY(), baseZ + z);
                        final BlockState state = sourceAccessor.getBlockState(local);
                        if (!state.isAir()) {
                            targetAccessor.setBlock(local, state, 3, 512);
                        }
                    }
                }
            }
        }

        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.clone.success"), false);
        return 1;
    }

    private static int spawnSphere(final CommandContext<CommandSource> ctx, final BlockState material, @Nullable final String name) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();

        final SubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);

        final org.joml.Vector3d playerPos = JOMLConversion.atCenterOf(new BlockPos(source.getPosition()));

        final Pose3d pose = new Pose3d();
        pose.position().set(playerPos.x, playerPos.y, playerPos.z);

        final SubLevel subLevel = plotContainer.allocateNewSubLevel(pose);
        subLevel.setName(name);

        final LevelPlot plot = subLevel.getPlot();

        final ChunkPos center = plot.getCenterChunk();

        final int radius = IntegerArgumentType.getInteger(ctx, "radius");
        final int radiusChunks = (radius + 8) / 16;
        for (int x = -radiusChunks; x <= radiusChunks; x++) {
            for (int z = -radiusChunks; z <= radiusChunks; z++) {
                plot.newEmptyChunk(new ChunkPos(center.x + x, center.z + z));
            }
        }

        final EmbeddedPlotLevelAccessor plotAccessor = accessor(plot);
        final BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -radius; y <= radius; y++) {
                    pos.set(x, y, z);
                    if (pos.distSqr(BlockPos.ZERO) <= radius * radius) {
                        plotAccessor.setBlock(pos, material, 3, 512);
                    }
                }
            }
        }
        subLevel.updateLastPose();

        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.success", "sphere"), false);
        return 1;
    }

    private static int executeSpawnSchematicCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();
        final ServerWorld level = source.getLevel();

        final Template template = SchematicLoader.loadSchematic(level, new ResourceLocation("sable", StringArgumentType.getString(ctx, "name")));

        if (template == null) {
            source.sendFailure(new TranslationTextComponent("commands.sable.place_schematic.failure"));
            return 0;
        }

        final SubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);

        final org.joml.Vector3d spawnPos = JOMLConversion.toJOML(source.getPosition());

        final Pose3d pose = new Pose3d();
        pose.position().set(spawnPos.x, spawnPos.y, spawnPos.z);

        final SubLevel sublevel = plotContainer.allocateNewSubLevel(pose);
        final LevelPlot plot = sublevel.getPlot();

        final ChunkPos center = plot.getCenterChunk();

        final MutableBoundingBox bounds = template.getBoundingBox(BlockPos.ZERO, Rotation.NONE, BlockPos.ZERO, Mirror.NONE);

        final int minChunkX = bounds.x0 >> 4;
        final int minChunkZ = bounds.z0 >> 4;

        final int maxChunkX = bounds.x1 >> 4;
        final int maxChunkZ = bounds.z1 >> 4;

        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                plot.newEmptyChunk(new ChunkPos(center.x + x, center.z + z));
            }
        }

        final EmbeddedPlotLevelAccessor embedded = accessor(plot);
        // 1.16.5: EmbeddedPlotLevelAccessor does not implement IServerWorld, place blocks directly.
        final PlacementSettings placementSettings = new PlacementSettings();
        for (final Template.BlockInfo info : template.filterBlocks(BlockPos.ZERO, placementSettings, null)) {
            embedded.setBlock(info.pos, info.state, 3, 512);
        }
        sublevel.updateLastPose();
        sublevel.logicalPose().position().set(spawnPos.x, spawnPos.y, spawnPos.z);

        source.sendSuccess(new TranslationTextComponent("commands.sable.place_schematic.success"), false);
        return 1;
    }

    private static int executeSpawnRopeTestCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();

        final ServerSubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);
        final SubLevelPhysicsSystem system = SableCommandHelper.requireSubLevelPhysicsSystem(plotContainer);

        final org.joml.Vector3d playerPos = JOMLConversion.atCenterOf(new BlockPos(source.getPosition()));
        final Collection<org.joml.Vector3d> points = new ObjectArrayList<>();

        for (int i = 0; i < 10; i++) {
            points.add(new org.joml.Vector3d(playerPos).add(i, 0, 0));
        }

        final RopePhysicsObject object = new RopePhysicsObject(points, 0.25);
        try {
            final RopeHandle handle = system.getPipeline().addRope(object);
            handle.setAttachment(RopeHandle.AttachmentPoint.START, playerPos, null);
        } catch (final UnsupportedOperationException e) {
            source.sendFailure(new StringTextComponent("rope_test is not supported by the current physics pipeline"));
            return 0;
        }

        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.success", "rope_test"), false);
        return 1;
    }


    private static int executeSpawnJointTestCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
        // 1.16.5 port downgrade: PhysicsPipeline does not provide addConstraint yet.
        ctx.getSource().sendFailure(new StringTextComponent("joint_test is not available in this 1.16.5 build"));
        return 0;
    }

    private static int spawnSlopeTest(final CommandContext<CommandSource> ctx, final @Nullable String name) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();

        final ServerSubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);

        final org.joml.Vector3d playerPos = JOMLConversion.atCenterOf(new BlockPos(source.getPosition()));

        final int gridSize = 9;
        final double yawRange = Math.toRadians(90.0);
        final double pitchRange = Math.toRadians(90.00);
        final int rad = 3;

        final int spacing = rad * 2 + 2;
        for (int xo = 0; xo <= gridSize; xo++) {
                for (int zo = 0; zo <= gridSize; zo++) {

                    final Pose3d pose1 = new Pose3d();
                    pose1.position().set(playerPos.x, playerPos.y, playerPos.z);

                    final ServerSubLevel subLevel = (ServerSubLevel) plotContainer.allocateNewSubLevel(pose1);
                    subLevel.setName(name);

                    final LevelPlot plotA = subLevel.getPlot();

                    final BlockState block = Blocks.END_STONE.defaultBlockState();
                    plotA.newEmptyChunk(plotA.getCenterChunk());

                    for (int lx = -rad; lx < rad; lx ++)  {
                        for (int lz = -rad; lz < rad; lz++) {
                            accessor(plotA).setBlock(new BlockPos(lx, 0, lz), block, 3, 512);
                        }
                    }

                    final org.joml.Vector3d pos = new org.joml.Vector3d(playerPos.x + xo * spacing, playerPos.y, playerPos.z + zo * spacing);
                    final Quaterniond orientation = new Quaterniond();

                    orientation.rotateY(xo * yawRange / gridSize);
                    orientation.rotateX(zo * pitchRange / gridSize);

                    SableCommandHelper.requireSubLevelPhysicsPipeline(ctx).teleport(subLevel, pos, orientation);
                }
        }
        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.success", "slope_test"), false);
        return 1;
    }

    private static int spawnGrid(final CommandContext<CommandSource> ctx, final BlockState material, final @Nullable String name) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();

        final SubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);

        final org.joml.Vector3d playerPos = JOMLConversion.toJOML(source.getPosition());

        final int sideLength = IntegerArgumentType.getInteger(ctx, "sideLength");

        final org.joml.Vector3d[] positions = new org.joml.Vector3d[sideLength * sideLength * sideLength];

        for (int x = 0; x < sideLength; x++) {
            for (int z = 0; z < sideLength; z++) {
                for (int y = 0; y < sideLength; y++) {
                    positions[x * sideLength * sideLength + z * sideLength + y] = new org.joml.Vector3d(x, y, z).mul(2.1).add(playerPos);
                }
            }
        }

        for (final org.joml.Vector3d subLevelPos : positions) {
            final Pose3d pose = new Pose3d();
            pose.position().set(subLevelPos.x, subLevelPos.y, subLevelPos.z);

            final SubLevel subLevel = plotContainer.allocateNewSubLevel(pose);
            subLevel.setName(name);
            final LevelPlot plot = subLevel.getPlot();

            final ChunkPos center = plot.getCenterChunk();
            plot.newEmptyChunk(center);

            accessor(plot).setBlock(BlockPos.ZERO, material, 3, 512);
            subLevel.updateLastPose();
        }

        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.success", "grid"), false);
        return 1;
    }

    private static int spawnBlock(final CommandContext<CommandSource> ctx, final BlockState material, final @Nullable String name) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();

        final SubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);

        final org.joml.Vector3d playerPos = JOMLConversion.toJOML(source.getPosition());

        final Pose3d pose = new Pose3d();
        pose.position().set(playerPos.x, playerPos.y, playerPos.z);

        final SubLevel subLevel = plotContainer.allocateNewSubLevel(pose);
        subLevel.setName(name);
        final LevelPlot plot = subLevel.getPlot();

        final ChunkPos center = plot.getCenterChunk();
        plot.newEmptyChunk(center);

        accessor(plot).setBlock(BlockPos.ZERO, material, 3, 512);
        subLevel.updateLastPose();

        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.success", "block"), false);
        return 1;
    }

    private static int spawnPlatform(final CommandContext<CommandSource> ctx, final BlockState material, final @Nullable String name) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();

        final SubLevelContainer plotContainer = SableCommandHelper.requireSubLevelContainer(ctx);

        final org.joml.Vector3d playerPos = JOMLConversion.toJOML(source.getPosition());

        final Pose3d pose = new Pose3d();
        pose.position().set(playerPos.x, playerPos.y, playerPos.z);

        final SubLevel subLevel = plotContainer.allocateNewSubLevel(pose);
        subLevel.setName(name);
        final LevelPlot plot = subLevel.getPlot();

        final ChunkPos center = plot.getCenterChunk();

        final int size = IntegerArgumentType.getInteger(ctx, "size");
        final int radiusChunks = (size + 8) / 16;
        for (int x = -radiusChunks; x <= radiusChunks; x++) {
            for (int z = -radiusChunks; z <= radiusChunks; z++) {
                plot.newEmptyChunk(new ChunkPos(center.x + x, center.z + z));
            }
        }
        for (int x = -size; x <= size; x++) {
            for (int z = -size; z <= size; z++) {
                accessor(plot).setBlock(new BlockPos(x, 0, z), material, 2, 512);
            }
        }

        // 1.16.5: blocks are written directly into plot chunks (not the normal chunk system),
        // so refresh the plot bounding box and physics mass tracker before the first tick,
        // otherwise processSubLevelRemovals() would delete the sub-level for having mass 0.
        plot.rebuildAllChunkBoundingBoxes();
        final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
        serverSubLevel.buildMassTracker();
        serverSubLevel.updateMergedMassData(1.0f);
        if (serverSubLevel.getMassTracker().getCenterOfMass() != null) {
            SableCommandHelper.requireSubLevelPhysicsPipeline(ctx).onStatsChanged(serverSubLevel);
        }

        subLevel.updateLastPose();
        SableCommandHelper.requireSubLevelPhysicsPipeline(ctx).teleport(
                serverSubLevel,
                new org.joml.Vector3d(playerPos.x, playerPos.y, playerPos.z),
                pose.orientation()
        );

        source.sendSuccess(new TranslationTextComponent("commands.sable.spawn.success", "platform"), false);
        return 1;
    }

}
package dev.ryanhcode.sable.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.api.command.SableCommandHelper;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.util.text.*;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Unit;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.Collection;
import java.util.Formatter;
import java.util.Locale;

public class SableCommand {

    public static void register(final CommandDispatcher<CommandSource> dispatcher) {
        final LiteralArgumentBuilder<CommandSource> sableBuilder = Commands.literal("sable")
                .requires(commandSourceStack -> commandSourceStack.hasPermission(2));

        SablePhysicsCommands.register(sableBuilder);
        // SableSpawnCommands.register(sableBuilder);
        SableSubLevelCommands.register(sableBuilder);
        SableAssembleCommands.register(sableBuilder);
        // SableStorageCommands.register(sableBuilder);

        final LiteralArgumentBuilder<CommandSource> debugBuilder = Commands.literal("debug");

        // SableJointCommands.register(debugBuilder);
        // SableConfigCommands.register(debugBuilder);

        sableBuilder
                .then(debugBuilder);

        sableBuilder
                .then(Commands.literal("engage_gizmo")
                        .executes(SableCommand::executeEnableGizmoCommand))

                .then(Commands.literal("paused")
                        .executes(SableCommand::executeTogglePhysicsPausedCommand)
                        .then(Commands.argument("paused", BoolArgumentType.bool())
                                .executes(SableCommand::executeSetPhysicsPausedCommand)))

                // Forceload commands disabled - ticket system not yet ported to 1.16.5
                // .then(Commands.literal("forceload")
                //         .then(Commands.literal("add").then(Commands.argument("sub_level", SubLevelArgumentType.subLevels())
                //                 .executes(SableCommand::executeForceloadAddCommand)))
                //         .then(Commands.literal("remove").then(Commands.argument("sub_level", SubLevelArgumentType.subLevels())
                //                 .executes(SableCommand::executeForceloadRemoveCommand)))
                // )
                .then(Commands.literal("info").then(Commands.argument("sub_level", SubLevelArgumentType.subLevels())
                        .executes(SableCommand::executeInfoCommand)));

        dispatcher.register(sableBuilder);
    }

    private static int executeEnableGizmoCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();
        final ServerPlayerEntity player = source.getPlayerOrException();

        SableCommandHelper.requireSubLevelPhysicsSystem(ctx).setPaused(true);

        return 1;
    }

    private static int executeTogglePhysicsPausedCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
        final boolean pause = !SableCommandHelper.requireSubLevelPhysicsSystem(ctx).getPaused();
        SableCommandHelper.requireSubLevelPhysicsSystem(ctx).setPaused(pause);

        ctx.getSource().sendSuccess(new TranslationTextComponent("commands.sable.physics.paused_toggled.success", Boolean.toString(pause)), true);
        return 1;
    }

    private static int executeSetPhysicsPausedCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
        final boolean pause = BoolArgumentType.getBool(ctx, "paused");

        SableCommandHelper.requireSubLevelPhysicsSystem(ctx).setPaused(pause);

        ctx.getSource().sendSuccess(new TranslationTextComponent("commands.sable.physics.paused.success", Boolean.toString(pause)), true);
        return 1;
    }

    // Forceload commands disabled - ticket system not yet ported to 1.16.5
    // private static int executeForceloadAddCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
    //     final CommandSource source = ctx.getSource();
    //     final ServerSubLevelContainer container = SableCommandHelper.requireSubLevelContainer(source);
    //     final Collection<ServerSubLevel> subLevels = SubLevelArgumentType.getSubLevels(ctx, "sub_level");
    //
    //     int count = 0;
    //     for (final ServerSubLevel subLevel : subLevels) {
    //         if (container.addForceLoadTicket(subLevel, SubLevelLoadingTicketType.COMMAND_FORCED, Unit.INSTANCE)) {
    //             count++;
    //         }
    //     }
    //
    //     final int finalCount = count;
    //     source.sendSuccess(new TranslationTextComponent("commands.sable.forceload.add.count", finalCount), true);
    //     return count;
    // }
    //
    // private static int executeForceloadRemoveCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
    //     final CommandSource source = ctx.getSource();
    //     final ServerSubLevelContainer container = SableCommandHelper.requireSubLevelContainer(source);
    //     final Collection<ServerSubLevel> subLevels = SubLevelArgumentType.getSubLevels(ctx, "sub_level");
    //
    //     int count = 0;
    //     for (final ServerSubLevel subLevel : subLevels) {
    //         if (container.removeForceLoadTicket(subLevel, SubLevelLoadingTicketType.COMMAND_FORCED, Unit.INSTANCE)) {
    //             count++;
    //         }
    //     }
    //
    //     final int finalCount = count;
    //     source.sendSuccess(new TranslationTextComponent("commands.sable.forceload.remove.count", finalCount), true);
    //     return count;
    // }

    private static int executeInfoCommand(final CommandContext<CommandSource> ctx) throws CommandSyntaxException {
        final CommandSource source = ctx.getSource();
        final ServerSubLevelContainer container = SableCommandHelper.requireSubLevelContainer(source);
        final Collection<ServerSubLevel> subLevels = SubLevelArgumentType.getSubLevels(ctx, "sub_level");

        if (subLevels.isEmpty()) {
            throw SableCommandHelper.ERROR_NO_SUB_LEVELS_FOUND.create();
        }

        source.sendSuccess(new TranslationTextComponent("commands.sable.info.count", subLevels.size()), false);
        for (final ServerSubLevel subLevel : subLevels) {
            final Pose3dc pose = subLevel.logicalPose();
            {
                final String uuid = subLevel.getUniqueId().toString();
                final TranslationTextComponent nameComponent = new TranslationTextComponent("commands.sable.info.name",
                        new StringTextComponent(subLevel.getName() != null ? subLevel.getName() : uuid));
                nameComponent.setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, uuid))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new StringTextComponent(uuid)))
                        .withColor(TextFormatting.GRAY));
                source.sendSuccess(nameComponent, false);
            }
            {
                final Vector3dc pos = pose.position();
                final GlobalSavedSubLevelPointer pointer = subLevel.getLastSerializationPointer();
                final ResourceLocation dimension = subLevel.getLevel().dimension().location();
                final ITextComponent fileId = new TranslationTextComponent("commands.sable.info.name.tooltip",
                        pointer != null ? pointer.toString() : "None yet");
                final TranslationTextComponent posComponent = new TranslationTextComponent("commands.sable.info.position",
                        pos.x(), pos.y(), pos.z());
                posComponent.setStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND,
                        new Formatter().format(Locale.ROOT, "/execute in %s run tp @s %.2f %.2f %.2f",
                                dimension, pos.x(), pos.y(), pos.z()).toString()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, fileId))
                        .withColor(TextFormatting.GRAY));
                source.sendSuccess(posComponent, false);
            }
            {
                final Quaterniondc orientation = pose.orientation();
                source.sendSuccess(new TranslationTextComponent("commands.sable.info.orientation",
                        orientation.x(), orientation.y(), orientation.z(), orientation.w()), false);
            }
            {
                source.sendSuccess(new TranslationTextComponent("commands.sable.info.mass", subLevel.getMassTracker().getMass()), false);
            }

            final SubLevelPhysicsSystem physicsSystem = container.physicsSystem();
            final RigidBodyHandle handle = physicsSystem.getPhysicsHandle(subLevel);
            {
                final Vector3dc lv = handle.getLinearVelocity(new Vector3d());
                source.sendSuccess(new TranslationTextComponent("commands.sable.info.linear_velocity",
                        lv.x(), lv.y(), lv.z()), false);
            }
            {
                final Vector3dc av = handle.getAngularVelocity(new Vector3d());
                source.sendSuccess(new TranslationTextComponent("commands.sable.info.angular_velocity",
                        av.x(), av.y(), av.z()), false);
            }
        }
        return subLevels.size();
    }
}
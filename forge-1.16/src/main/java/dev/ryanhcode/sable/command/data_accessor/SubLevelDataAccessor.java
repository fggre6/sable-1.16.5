package dev.ryanhcode.sable.command.data_accessor;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.arguments.NBTPathArgument;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.command.impl.data.IDataAccessor;
import net.minecraft.command.impl.data.DataCommand;

import java.util.Locale;
import java.util.function.Function;

public class SubLevelDataAccessor implements IDataAccessor {
    public static final Function<String, DataCommand.IDataProvider> PROVIDER = string -> new DataCommand.IDataProvider() {
        @Override
        public IDataAccessor access(final CommandContext<CommandSource> commandContext) throws CommandSyntaxException {
            return new SubLevelDataAccessor((ServerSubLevel) SubLevelArgumentType.getSingleSubLevel(commandContext, string));
        }

        @Override
        public ArgumentBuilder<CommandSource, ?> wrap(
                final ArgumentBuilder<CommandSource, ?> argumentBuilder, final Function<ArgumentBuilder<CommandSource, ?>, ArgumentBuilder<CommandSource, ?>> function
        ) {
            return argumentBuilder.then(
                    Commands.literal("sub_level").then(function.apply(Commands.argument(string, SubLevelArgumentType.singleSubLevel())))
            );
        }
    };
    private final ServerSubLevel subLevel;

    public SubLevelDataAccessor(final ServerSubLevel subLevel) {
        this.subLevel = subLevel;
    }

    @Override
    public void setData(final CompoundNBT compoundTag) {
        this.subLevel.setUserDataTag(compoundTag);
    }

    @Override
    public CompoundNBT getData() {
        final CompoundNBT userTag = this.subLevel.getUserDataTag();
        return userTag != null ? userTag : new CompoundNBT();
    }

    @Override
    public ITextComponent getModifiedSuccess() {
        return new TranslationTextComponent("commands.data.sub_level.modified", this.subLevel.toString());
    }

    @Override
    public ITextComponent getPrintSuccess(final INBT tag) {
        return new TranslationTextComponent("commands.data.sub_level.query", this.subLevel.toString(), tag.getPrettyDisplay());
    }

    @Override
    public ITextComponent getPrintSuccess(final NBTPathArgument.NBTPath nbtPath, final double d, final int i) {
        return new TranslationTextComponent(
                "commands.data.sub_level.get", nbtPath.toString(), this.subLevel.toString(), String.format(Locale.ROOT, "%.2f", d), i
        );
    }}
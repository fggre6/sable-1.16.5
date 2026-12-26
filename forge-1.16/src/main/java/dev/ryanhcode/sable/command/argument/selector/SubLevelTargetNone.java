package dev.ryanhcode.sable.command.argument.selector;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.command.CommandSource;

import java.util.Collection;
import java.util.Collections;

public class SubLevelTargetNone extends SubLevelTarget {
    public static SubLevelTargetNone INSTANCE = new SubLevelTargetNone();
    private SubLevelTargetNone() {}
    @Override
    public Collection<ServerSubLevel> getSubLevels(CommandSource source) throws CommandSyntaxException {
        return Collections.emptyList();
    }
}
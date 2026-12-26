package dev.ryanhcode.sable.command.argument.selector;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.command.CommandSource;

import java.util.Collection;
import java.util.Collections;
import java.util.UUID;

public class SubLevelTargetUUID extends SubLevelTarget {
    private final UUID target;

    public SubLevelTargetUUID(final UUID target) {
        this.target = target;
    }

    @Override
    public Collection<ServerSubLevel> getSubLevels(final CommandSource source) throws CommandSyntaxException {
        final ServerSubLevel subLevel = (ServerSubLevel) ServerSubLevelContainer.getContainer(source.getLevel()).getSubLevel(this.target);

        if (subLevel == null) {
            throw SubLevelArgumentType.ERROR_CANNOT_FIND_SUB_LEVEL.create();
        }

        return Collections.singletonList(subLevel);
    }
}
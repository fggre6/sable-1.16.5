package dev.ryanhcode.sable.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;

public class SableDistUtil {

    /**
     * @return the client level
     */
    public static World getClientLevel() {
        return Minecraft.getInstance().level;
    }

    /**
     * @return if level inherits from {@link ClientWorld}
     */
    public static boolean isClientLevel(final World level) {
        return level instanceof ClientWorld;
    }
}
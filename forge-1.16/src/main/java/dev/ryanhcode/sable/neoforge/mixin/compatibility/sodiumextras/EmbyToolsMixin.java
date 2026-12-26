package dev.ryanhcode.sable.neoforge.mixin.compatibility.sodiumextras;

import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import toni.sodiumextras.EmbyTools;

@Mixin(EmbyTools.class)
public class EmbyToolsMixin {

    /**
     * @author Ocelot
     * @reason Take into account sub-levels
     */
    @Overwrite
    public static boolean isEntityWithinDistance(final BlockPos bePos, final Vector3d camVec, final int maxHeight, final int maxDistanceSquare) {
        return Sable.HELPER.distanceSquaredWithSubLevels(Minecraft.getInstance().level, bePos.getX() + 0.5, bePos.getY() + 0.5, bePos.getZ() + 0.5, camVec.x, camVec.y, camVec.z) < maxDistanceSquare;
    }
}
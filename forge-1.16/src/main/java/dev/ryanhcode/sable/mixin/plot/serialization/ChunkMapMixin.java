package dev.ryanhcode.sable.mixin.plot.serialization;

import net.minecraft.world.server.ChunkManager;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Queue;

@Mixin(ChunkManager.class)
public class ChunkMapMixin {

    @Mutable
    @Shadow
    @Final
    private Queue<Runnable> unloadQueue;

    @Shadow
    @Final
    private ServerWorld level;

}

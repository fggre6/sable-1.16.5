package dev.ryanhcode.sable.mixin.plot;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.world.server.ChunkManager;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.stream.Stream;

/**
 * Hooks into getPlayers so that packets sent regarding plot chunks are also sent to players tracking the sub-level containing the plot.
 * <p>
 * 1.16.5 adaptation:
 * - {@code getPlayers} returns {@code Stream<ServerPlayerEntity>} instead of {@code List}
 * - {@code isChunkTracked} doesn't exist in 1.16.5; tracking is handled by {@code getPlayers}
 * - {@code anyPlayerCloseEnoughForSpawning} → {@code noPlayersCloseForSpawning} (inverted logic)
 */
@Mixin(ChunkManager.class)
public class ChunkMapMixin {

    @Shadow(remap = false)
    @Final
    private ServerWorld field_219255_i; // level

    @Inject(method = "getPlayers", at = @At("HEAD"), cancellable = true)
    private void sable$getPlayers(final ChunkPos chunkPos, final boolean bl, final CallbackInfoReturnable<Stream<ServerPlayerEntity>> cir) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.field_219255_i);
        if (container == null) {
            return;
        }

        if (container.inBounds(chunkPos)) {
            final List<ServerPlayerEntity> players = container.getPlayersTracking(chunkPos);
            // 1.16.5: getPlayers returns Stream, not List
            cir.setReturnValue(players.stream());
        }
    }

    // 1.16.5: isChunkTracked doesn't exist. Tracking for plot chunks is handled
    // by the getPlayers injection above - any code checking getPlayers for a plot
    // chunk will receive the sub-level's tracking players.

    // 1.16.5: anyPlayerCloseEnoughForSpawning → noPlayersCloseForSpawning (inverted logic)
    // Original: return true if any player is close enough for spawning
    // 1.16.5: noPlayersCloseForSpawning returns true if NO players are close
    // So we return false (players ARE close) when the sub-level has tracking players
    @Inject(method = "noPlayersCloseForSpawning", at = @At("HEAD"), cancellable = true)
    private void sable$noPlayersCloseForSpawning(final ChunkPos chunkPos, final CallbackInfoReturnable<Boolean> cir) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.field_219255_i);
        if (container == null) {
            return;
        }

        if (container.inBounds(chunkPos)) {
            final LevelPlot plot = container.getPlot(chunkPos);
            if (plot != null) {
                final ServerSubLevel subLevel = (ServerSubLevel) plot.getSubLevel();
                // Return false (not "no players close") if sub-level has tracking players
                cir.setReturnValue(subLevel.getTrackingPlayers().isEmpty());
            }
        }
    }

}

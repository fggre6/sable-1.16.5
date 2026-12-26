package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.contraptions;

import dev.engine_room.flywheel.impl.visualization.VisualizationEventHandler;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.neoforge.compatibility.flywheel.FlywheelCompatNeoForge;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VisualizationEventHandler.class)
public class VisualizationEventHandlerMixin {

    @Inject(method = "onEntityJoinLevel", at = @At("TAIL"))
    private static void sable$onEntityJoinLevel(final World level, final Entity entity, final CallbackInfo ci) {
        final SubLevel subLevel = Sable.HELPER.getContaining(entity);

        if (subLevel != null) {
            FlywheelCompatNeoForge.createRenderInfo(level, subLevel);
        }
    }
}
package dev.ryanhcode.sable.mixin.water_occlusion;

import dev.ryanhcode.sable.mixinterface.water_occlusion.WaterOcclusionContainerHolder;
import dev.ryanhcode.sable.platform.SablePlatform;
import dev.ryanhcode.sable.sublevel.water_occlusion.ServerWaterOcclusionContainer;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Adds a {@link WaterOcclusionContainer} to the server levels
 */
@Mixin(ServerWorld.class)
public class ServerLevelMixin implements WaterOcclusionContainerHolder {

    @Unique
    private final WaterOcclusionContainer<?> sable$waterOcclusionContainer = this.sable$createWaterOcclusionContainer();

    @Unique
    private WaterOcclusionContainer<?> sable$createWaterOcclusionContainer() {
        final World self = (World) (Object) this;
        if (SablePlatform.INSTANCE.isWrappedLevel(self)) {
            return null;
        }
        return ServerWaterOcclusionContainer.create(self);
    }

    @Override
    public WaterOcclusionContainer<?> sable$getWaterOcclusionContainer() {
        return this.sable$waterOcclusionContainer;
    }
}
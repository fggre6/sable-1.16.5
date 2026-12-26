package dev.ryanhcode.sable.mixin.debug_render;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.overlay.DebugOverlayGui;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

@Mixin(DebugOverlayGui.class)
public abstract class DebugScreenOverlayMixin {

    @Shadow protected abstract World getLevel();

    @ModifyVariable(method = "getSystemInformation", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;showOnlyReducedInfo()Z", shift = At.Shift.BEFORE), ordinal = 0)
    public List<String> sable$addDebugInfo(final List<String> value) {
        final SubLevelContainer container = SubLevelContainer.getContainer(Minecraft.getInstance().level);

        value.add("");
        value.add(TextFormatting.UNDERLINE + "Sable");
        if (container instanceof ClientSubLevelContainer) {
            final ClientSubLevelContainer clientContainer = (ClientSubLevelContainer) container;
            clientContainer.addDebugInfo(value::add);
        }
        SubLevelRenderDispatcher.get().addDebugInfo(value::add);

        return value;
    }
}
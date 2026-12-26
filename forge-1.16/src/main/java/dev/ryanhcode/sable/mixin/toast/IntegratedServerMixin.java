package dev.ryanhcode.sable.mixin.toast;

import dev.ryanhcode.sable.index.SableToasts;
import dev.ryanhcode.sable.mixinterface.toast.SableToastableServer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.toasts.SystemToast;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(IntegratedServer.class)
public class IntegratedServerMixin implements SableToastableServer {
    @Shadow(remap = false) @Final private Minecraft field_71349_l; // minecraft

    @Override
    public void sable$reportSubLevelLoadFailure(final GlobalSavedSubLevelPointer pointer) {
        SystemToast.addOrUpdate(
                this.field_71349_l.getToasts(),
                SableToasts.SUB_LEVEL_LOAD_FAILURE,
                new TranslationTextComponent("sub_level.toast.loadFailure", new StringTextComponent(pointer.toString())).withStyle(TextFormatting.RED),
                new TranslationTextComponent("sub_level.toast.checkLog")
        );
    }

    @Override
    public void sable$reportSubLevelSaveFailure(final SubLevelData data) {
        SystemToast.addOrUpdate(
                this.field_71349_l.getToasts(),
                SableToasts.SUB_LEVEL_SAVE_FAILURE,
                new TranslationTextComponent("sub_level.toast.saveFailure", new StringTextComponent(data.toString())).withStyle(TextFormatting.RED),
                new TranslationTextComponent("sub_level.toast.checkLog")
        );
    }

    @Override
    public void sable$reportSubLevelPhysicsFailure(final ServerSubLevel data) {
        SystemToast.addOrUpdate(
                this.field_71349_l.getToasts(),
                SableToasts.SUB_LEVEL_PHYSICS_FAILURE,
                new TranslationTextComponent("sub_level.toast.physicsFailure", new StringTextComponent(data.toString())).withStyle(TextFormatting.RED),
                new TranslationTextComponent("sub_level.toast.attemptingRecovery")
        );
    }
}
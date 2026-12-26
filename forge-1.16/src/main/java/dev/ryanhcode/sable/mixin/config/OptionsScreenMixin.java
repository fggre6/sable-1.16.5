package dev.ryanhcode.sable.mixin.config;

import dev.ryanhcode.sable.config.SubLevelSettingsScreen;
import net.minecraft.client.GameSettings;
import net.minecraft.client.gui.screen.OptionsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a button to the vanilla {@link OptionsScreen} that opens the Sable sub-level settings screen
 * when playing on an integrated server.
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {

    @Shadow(aliases = {"field_146443_h"}) @Final private GameSettings options;

    protected OptionsScreenMixin(final ITextComponent component) {
        super(component);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void sable$addConfigButton(final CallbackInfo ci) {
        if (this.minecraft.level == null || !this.minecraft.hasSingleplayerServer()) {
            return;
        }

        this.addButton(new Button(this.width / 2 - 100, this.height / 6 + 144, 200, 20,
                SubLevelSettingsScreen.TITLE,
                (button) -> this.minecraft.setScreen(new SubLevelSettingsScreen(this, this.options, SubLevelSettingsScreen.TITLE))));
    }
}

package dev.ryanhcode.sable.mixin.options;

import net.minecraft.client.GameSettings;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.OptionsScreen;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Adds a button to access the sable menu on integrated servers to the {@link OptionsScreen}
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {

    @Shadow(aliases = {"field_146443_h"}) @Final private GameSettings options;

    protected OptionsScreenMixin(final ITextComponent component) {
        super(component);
    }

}

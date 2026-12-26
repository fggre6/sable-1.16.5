package foundry.veil.api.client.editor;

import net.minecraft.util.text.ITextComponent;

/**
 * Veil shim - Single window inspector for 1.16.5.
 */
public abstract class SingleWindowInspector {

    protected abstract void renderComponents();

    public abstract ITextComponent getDisplayName();
}
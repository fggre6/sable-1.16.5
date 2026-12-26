package dev.ryanhcode.sable.api.physics.force;

import net.minecraft.util.text.ITextComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ForceGroup {
    @NotNull
    private final ITextComponent name;
    @Nullable
    private final ITextComponent description;
    private final int color;
    private final boolean defaultDisplayed;

    public ForceGroup(@NotNull ITextComponent name, @Nullable ITextComponent description, int color, boolean defaultDisplayed) {
        this.name = name;
        this.description = description;
        this.color = color;
        this.defaultDisplayed = defaultDisplayed;
    }

    @NotNull
    public ITextComponent getName() {
        return this.name;
    }

    @Nullable
    public ITextComponent getDescription() {
        return this.description;
    }

    public int getColor() {
        return this.color;
    }

    public boolean isDefaultDisplayed() {
        return this.defaultDisplayed;
    }
}

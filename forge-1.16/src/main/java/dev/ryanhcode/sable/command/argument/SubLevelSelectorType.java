package dev.ryanhcode.sable.command.argument;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

public enum SubLevelSelectorType {
    ALL('e', new TranslationTextComponent("argument.sable.body.selector.all"), false),
    NEAREST('n', new TranslationTextComponent("argument.sable.body.selector.nearest"), true),
    RANDOM('r', new TranslationTextComponent("argument.sable.body.selector.random"), true),
    VIEWED('v', new TranslationTextComponent("argument.sable.body.selector.viewed"), true),
    LATEST('l', new TranslationTextComponent("argument.sable.body.selector.latest"), true),
    TRACKING('t', new TranslationTextComponent("argument.sable.body.selector.tracking"), true),
    INSIDE('i', new TranslationTextComponent("argument.sable.body.selector.inside"), true);

    private final char selector;
    private final ITextComponent tooltip;
    private final boolean single;

    SubLevelSelectorType(final char selector, final ITextComponent tooltip, final boolean single) {
        this.selector = selector;
        this.tooltip = tooltip;
        this.single = single;
    }

    public static SubLevelSelectorType of(final char c) {
        for (final SubLevelSelectorType type : SubLevelSelectorType.values()) {
            if (type.selector == c) {
                return type;
            }
        }

        return null;
    }

    public char getChar() {
        return this.selector;
    }

    public ITextComponent getTooltip() {
        return this.tooltip;
    }

    public boolean single() {
        return this.single;
    }
}
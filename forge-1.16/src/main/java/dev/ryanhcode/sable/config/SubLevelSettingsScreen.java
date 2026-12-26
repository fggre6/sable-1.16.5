package dev.ryanhcode.sable.config;

import dev.ryanhcode.sable.SableServerConfig;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.client.GameSettings;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.list.OptionsRowList;
import net.minecraft.client.settings.SliderPercentageOption;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;

public class SubLevelSettingsScreen extends Screen {
    public static final ITextComponent TITLE = new TranslationTextComponent("options.sable_menu");

    private final Screen lastScreen;
    private final GameSettings options;
    private OptionsRowList list;

    public SubLevelSettingsScreen(final Screen optionsScreen, final GameSettings options, final ITextComponent component) {
        super(component);
        this.lastScreen = optionsScreen;
        this.options = options;
    }

    private static int getSubsteps(final ServerWorld level) {
        final SubLevelPhysicsSystem physicsSystem = SubLevelPhysicsSystem.get(level);
        if (physicsSystem != null) {
            return physicsSystem.getConfig().substepsPerTick;
        }
        return SableServerConfig.SUB_LEVEL_SUBSTEPS_PER_TICK.get();
    }

    @Override
    protected void init() {
        final IntegratedServer singleplayerServer = this.minecraft.getSingleplayerServer();

        this.list = new OptionsRowList(this.minecraft, this.width, this.height, 32, this.height - 32, 25);

        if (singleplayerServer != null) {
            final double min = 1.0;
            final double max = 10.0;

            this.list.addBig(new SliderPercentageOption(
                    "options.physics_steps",
                    min,
                    max,
                    1.0f,
                    (gs) -> (double) getSubsteps(singleplayerServer.overworld()),
                    (gs, val) -> {
                        SableServerConfig.SUB_LEVEL_SUBSTEPS_PER_TICK.set(val.intValue());
                        SableServerConfig.SPEC.save();
                        for (final ServerWorld level : singleplayerServer.getAllLevels()) {
                            final SubLevelPhysicsSystem physicsSystem = SubLevelPhysicsSystem.get(level);
                            if (physicsSystem == null) {
                                continue;
                            }
                            physicsSystem.getConfig().updateFromConfig();
                            physicsSystem.onConfigUpdated();
                        }
                    },
                    (gs, opt) -> new TranslationTextComponent("options.physics_steps_template", ((int) opt.get(gs)) * 20)
            ));
        }

        this.children.add(this.list);

        this.addButton(new Button(this.width / 2 - 100, this.height - 27, 200, 20,
                new TranslationTextComponent("gui.done"),
                (button) -> this.minecraft.setScreen(this.lastScreen)));
    }

    @Override
    public void render(final com.mojang.blaze3d.matrix.MatrixStack matrixStack, final int mouseX, final int mouseY, final float partialTicks) {
        this.renderBackground(matrixStack);
        this.list.render(matrixStack, mouseX, mouseY, partialTicks);
        drawCenteredString(matrixStack, this.font, this.title, this.width / 2, 8, 0xFFFFFF);
        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.lastScreen);
    }
}

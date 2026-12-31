package dev.ryanhcode.sable.forge;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.SableClientConfig;
import dev.ryanhcode.sable.SableConfig;
import dev.ryanhcode.sable.SableServerConfig;
import dev.ryanhcode.sable.command.SableCommand;
import dev.ryanhcode.sable.command.argument.SubLevelSelectorModifiers;
import dev.ryanhcode.sable.physics.config.FloatingBlockMaterialDataHandler;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinitionLoader;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.test.SubLevelMotionRecorder;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Sable.MOD_ID)
public class SableForge {

    public SableForge() {
        Sable.init();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        IEventBus forgeBus = MinecraftForge.EVENT_BUS;

        // Register commands
        forgeBus.addListener(this::registerCommand);

        // Register reload listeners
        forgeBus.addListener(this::registerReloadListeners);

        // Register sub-level selector modifiers
        SubLevelSelectorModifiers.registerModifiers();

        // Test observer: record per-tick motion of every sub-level into .sable/motion/<name>.json
        forgeBus.addListener(SubLevelMotionRecorder::onServerTick);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SableConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SableServerConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SableClientConfig.SPEC);

        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> SableForgeClient::init);
    }

    private void registerCommand(final RegisterCommandsEvent event) {
        SableCommand.register(event.getDispatcher());
    }

    private void registerReloadListeners(final AddReloadListenerEvent event) {
        event.addListener(PhysicsBlockPropertiesDefinitionLoader.INSTANCE);
        event.addListener(FloatingBlockMaterialDataHandler.ReloadListener.INSTANCE);
        event.addListener(DimensionPhysicsData.ReloadListener.INSTANCE);
    }
}
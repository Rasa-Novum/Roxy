package net.rasanovum.roxyhost;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.lang.ref.WeakReference;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
//? if >=1.20.1 {
import net.minecraftforge.client.event.RenderLevelStageEvent;
//?}
import net.minecraftforge.common.MinecraftForge;
//? if >=1.20.1 {
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
//?}
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.rasanovum.rosetta.event.ClientHooks;
import net.rasanovum.rosetta.loaders.Platform;
import net.rasanovum.roxy.bridge.RoxyModelTintBridge;
import net.rasanovum.roxy.client.RoxyClientWarnings;
//? if >=1.20.1 {
import net.rasanovum.roxy.compat.RoxyPowerGridCompat;
//?}
import net.rasanovum.roxy.loader.RoxyCrashReportHeader;
import net.rasanovum.roxy.loader.RoxyFabricRuntime;
import net.rasanovum.roxy.patch.RoxyVoxyLifecycle;
//? if >=1.20.1 {
import net.rasanovum.roxy.tfc.TfcCompatConfig;
//?}
import net.rasanovum.roxy.util.RoxyCompatLifecycle;

@Mod("voxy")
public final class RoxyVoxyForge {
    public RoxyVoxyForge() {
        RoxyCrashReportHeader.register();
        //? if >=1.20.1 {
        MinecraftForge.EVENT_BUS.addListener(this::onEntityLeaveLevel);
        //?}
        if (Platform.INSTANCE.isClientSide()) {
            ForgeClientBridge.register();
        }
    }

    //? if >=1.20.1 {
    private void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        RoxyPowerGridCompat.markServerRemoval(event.getEntity(), event.getLevel());
    }
    //?}

    private static final class ForgeClientBridge {
        private static WeakReference<Object> lastClientLevel = new WeakReference<>(null);

        private static void register() {
            RoxyCompatLifecycle.registerWorldUnloadHook(RoxyModelTintBridge::clear);
            //? if >=1.20.1 {
            RoxyCompatLifecycle.registerWorldUnloadHook(RoxyPowerGridCompat::onWorldUnload);
            net.rasanovum.roxy.patch.RoxyVoxyRenderPatch.registerMeshAcceptedListener(position -> {
                if (TfcCompatConfig.enabled()) {
                    net.rasanovum.roxy.tfc.TfcVoxyBridge.meshAccepted(position);
                }
            });
            //?}
            RoxyCompatLifecycle.registerResourceReloadHook(RoxyModelTintBridge::clear);
            IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
            net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(
                    net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                            (minecraft, parent) -> net.rasanovum.roxy.client.RoxyEmbeddiumOptions.createScreen(parent)));
            net.minecraftforge.fml.ModList.get().getModContainerById("roxy").ifPresent(container ->
                    container.registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                            () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                                    (minecraft, parent) -> net.rasanovum.roxy.client.RoxyEmbeddiumOptions.createScreen(parent))));
            modBus.addListener(ForgeClientBridge::onClientSetup);
            modBus.addListener(ForgeClientBridge::onRegisterClientReloadListeners);
            MinecraftForge.EVENT_BUS.addListener(ForgeClientBridge::onRegisterClientCommands);
            MinecraftForge.EVENT_BUS.addListener(ForgeClientBridge::onClientLoggingOut);
            //? if >=1.20.1 {
            MinecraftForge.EVENT_BUS.addListener(ForgeClientBridge::onRenderLevelStage);
            //?}
            ClientHooks.register(new ClientHooks.Callbacks() {
                @Override
                public void onEndClientTick() {
                    Object currentLevel = net.minecraft.client.Minecraft.getInstance().level;
                    Object previousLevel = lastClientLevel.get();
                    if (currentLevel != previousLevel) {
                        lastClientLevel = new WeakReference<>(currentLevel);
                        if (currentLevel == null) {
                            RoxyCompatLifecycle.onWorldUnload();
                        } else if (previousLevel != null) {
                            RoxyCompatLifecycle.onWorldChange();
                        }
                    }
                    RoxyVoxyLifecycle.tick();
                    //? if >=1.20.1 {
                    if (currentLevel == null)
                        net.rasanovum.roxyhost.tfc.RoxyTfcTerrainRefresh.reset();
                    RoxyPowerGridCompat.tick();
                    net.rasanovum.roxyhost.tfc.RoxyTfcProgress.tick();
                    //?}
                }
            });
            MinecraftForge.EVENT_BUS.addListener(RoxyClientWarnings::onScreenOpening);
        }

        private static void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> RoxyCompatLifecycle.onResourceReload());
        }

        private static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            if (lastClientLevel.get() != null) {
                lastClientLevel = new WeakReference<>(null);
                RoxyCompatLifecycle.onWorldUnload();
            }
        }

        private static void onClientSetup(FMLClientSetupEvent event) {
            RoxyFabricRuntime.initializeFabricEntrypoints();
            //? if >=1.20.1 {
            event.enqueueWork(net.rasanovum.roxy.client.RoxyEmbeddiumOptions::register);
            //?}
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
            //? if >=1.20.1 {
            if (TfcCompatConfig.installed()) event.getDispatcher().register(net.minecraft.commands.Commands.literal("roxy")
                    .then(net.minecraft.commands.Commands.literal("tfc")
                            .then(net.minecraft.commands.Commands.literal("status").executes(context -> {
                                context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                        net.rasanovum.roxy.tfc.TfcVoxyBridge.status()), false);
                                return 1;
                            }))
                            .then(net.minecraft.commands.Commands.literal("refresh")
                                    .requires(source -> TfcCompatConfig.enabled()).executes(context -> {
                                net.rasanovum.roxyhost.tfc.RoxyTfcBackfill.retryMissing();
                                net.rasanovum.roxy.tfc.TfcVoxyBridge.forceRefresh();
                                net.rasanovum.roxyhost.tfc.RoxyTfcTerrainRefresh.forceRefresh();
                                context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                        "Requested a background TFC terrain appearance refresh. "
                                                + net.rasanovum.roxy.tfc.TfcVoxyBridge.status()), false);
                                return 1;
                            }))));
            //?}
            if (event.getDispatcher().getRoot().getChild("voxy") == null) {
                try {
                    Class<?> commands = Class.forName("me.cortex.voxy.client.VoxyCommands");
                    Object command = commands.getMethod("register").invoke(null);
                    event.getDispatcher().register((LiteralArgumentBuilder) command);
                } catch (ReflectiveOperationException | LinkageError exception) {
                    System.err.println("Roxy: unable to register the Voxy client command: " + exception);
                }
            }
        }

        //? if >=1.20.1 {
        private static void onRenderLevelStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                RoxyPowerGridCompat.render(event);
            }
        }
        //?}
    }
}

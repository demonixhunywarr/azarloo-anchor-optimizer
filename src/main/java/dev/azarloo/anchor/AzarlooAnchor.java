package dev.azarloo.anchor;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AzarlooAnchor implements ClientModInitializer {
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("azarloo-anchor.txt");
    public static boolean enabled = true;

    @Override
    public void onInitializeClient() {
        try {
            if (Files.exists(CONFIG)) enabled = !Files.readString(CONFIG).trim().equals("off");
        } catch (IOException ignored) {
        }

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("azarloo").executes(ctx -> {
                enabled = !enabled;
                try {
                    Files.writeString(CONFIG, enabled ? "on" : "off");
                } catch (IOException ignored) {
                }
                ctx.getSource().sendFeedback(Component.literal("Azarloo's Anchor Optimizer: " + (enabled ? "ON" : "OFF")));
                return 1;
            })));
    }
}

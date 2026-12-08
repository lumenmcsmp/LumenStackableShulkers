package dev.lumenmc.stackableshulkers.client;

import dev.lumenmc.stackableshulkers.Config;
import dev.lumenmc.stackableshulkers.net.SizeInfo;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Takes the stack size from the server so slot clicks match what the server accepts. */
public class LumenStackableShulkersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (dev.lumenmc.stackableshulkers.Conflict.oldPresent()) return;
        ClientPlayNetworking.registerGlobalReceiver(SizeInfo.TYPE, (payload, context) ->
                context.client().execute(() -> Config.setRemote(payload.size())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Config.setRemote(-1));
    }
}

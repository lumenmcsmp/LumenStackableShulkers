package dev.lumenmc.stackableshulkers;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.lumenmc.stackableshulkers.net.SizeInfo;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class LumenStackableShulkers implements ModInitializer {
    public static final String MOD_ID = "lumenstackableshulkers";
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        if (Conflict.oldPresent()) {
            LOGGER.error(Conflict.MESSAGE);
            return;
        }
        Config.load();
        LOGGER.info("LumenStackableShulkers: empty shulker boxes stack to {}", Config.localSize());
        PayloadTypeRegistry.clientboundPlay().register(SizeInfo.TYPE, SizeInfo.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(handler.getPlayer()));

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, environment) -> {
                    var root = dispatcher.register(Commands.literal("lumenstackableshulkers")
                        .then(Commands.literal("get").executes(ctx -> {
                            int v = Config.localSize();
                            ctx.getSource().sendSuccess(() -> Lang.msg(ctx.getSource(), "lumenstackableshulkers.command.get", v), false);
                            return v;
                        }))
                        .then(Commands.literal("set")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("size", IntegerArgumentType.integer(1, 64)).executes(ctx -> {
                                    int wanted = IntegerArgumentType.getInteger(ctx, "size");
                                    int v = Config.snap(wanted);
                                    int old = Config.localSize();
                                    Config.setLocal(v);
                                    broadcast(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(() -> Lang.msg(ctx.getSource(), "lumenstackableshulkers.command.set", v)
                                            .append(v != wanted ? Lang.msg(ctx.getSource(), "lumenstackableshulkers.command.allowed") : Component.empty())
                                            .append(v < old ? Lang.msg(ctx.getSource(), "lumenstackableshulkers.command.shrunk", v) : Component.empty()), true);
                                    return v;
                                }))));
                    dispatcher.register(Commands.literal("stackableshulkers").redirect(root)); // old name
                });
    }

    public static void send(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, SizeInfo.TYPE)) ServerPlayNetworking.send(player, new SizeInfo(Config.localSize()));
    }

    public static void broadcast(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) send(p);
    }
}

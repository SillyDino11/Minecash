package com.minecash;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint: packets, economy, commands. Runs on servers and in singleplayer. */
public class Minecash implements ModInitializer {
	public static final String MOD_ID = "minecash";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playS2C().register(Payloads.Balance.ID, Payloads.Balance.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.Catalog.ID, Payloads.Catalog.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.Result.ID, Payloads.Result.CODEC);
		PayloadTypeRegistry.playC2S().register(Payloads.Action.ID, Payloads.Action.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.ID, (payload, context) ->
			ShopServer.handle(context.server(), context.player(), payload));

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			MinecashCommands.register(dispatcher));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			ShopServer.syncAll(server, handler.player));

		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Economy.unload());
	}
}

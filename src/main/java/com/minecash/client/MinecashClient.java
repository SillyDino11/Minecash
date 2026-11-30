package com.minecash.client;

import com.minecash.Minecash;
import com.minecash.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class MinecashClient implements ClientModInitializer {
	private static KeyBinding openMenuKey;

	/** The "open shop" key binding (used by the Settings tab to rebind it). */
	public static KeyBinding openMenuKey() {
		return openMenuKey;
	}

	@Override
	public void onInitializeClient() {
		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.minecash.open",
			InputUtil.Type.KEYSYM,
			GLFW.GLFW_KEY_J,
			KeyBinding.Category.create(Identifier.of(Minecash.MOD_ID, "main"))
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.wasPressed()) {
				if (client.player != null && client.currentScreen == null) {
					client.setScreen(new MinecashScreen());
				}
			}
		});

		// the balance counter
		HudElementRegistry.attachElementBefore(
			VanillaHudElements.CHAT,
			Identifier.of(Minecash.MOD_ID, "balance"),
			Hud::render
		);

		// data from the server
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Balance.ID, (payload, context) ->
			ClientState.balance = payload.amount());

		ClientPlayNetworking.registerGlobalReceiver(Payloads.Catalog.ID, (payload, context) ->
			ClientState.catalog = payload.entries());

		ClientPlayNetworking.registerGlobalReceiver(Payloads.Result.ID, (payload, context) -> {
			ClientState.setStatus(payload.ok(), payload.message());
			if (!HudConfig.get().sounds) return;
			MinecraftClient mc = MinecraftClient.getInstance();
			mc.getSoundManager().play(PositionedSoundInstance.master(
				payload.ok() ? SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : SoundEvents.ENTITY_VILLAGER_NO,
				payload.ok() ? 1.3f : 1.0f, 0.8f));
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());
	}
}

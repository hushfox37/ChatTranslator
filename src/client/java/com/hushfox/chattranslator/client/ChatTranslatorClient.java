package com.hushfox.chattranslator.client;

import com.hushfox.chattranslator.config.ConfigurationManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class ChatTranslatorClient implements ClientModInitializer {
	private static ClientTranslationController controller;

	@Override
	public void onInitializeClient() {
		ConfigurationManager configuration = new ConfigurationManager(FabricLoader.getInstance().getConfigDir());
		controller = new ClientTranslationController(configuration);

		ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, boundType, receivedAt) ->
			controller.receivePlayerMessage(message, signedMessage)
		);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				controller.receiveSystemMessage(message);
			}
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> controller.join(ServerIdentity.current(client)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> controller.disconnect());
		ClientTickEvents.END_CLIENT_TICK.register(client -> controller.tick());

		ChatTranslatorCommands.register(controller);
	}

	public static void onChatCleared() {
		if (controller != null) {
			controller.chatCleared();
		}
	}

	static ClientTranslationController controller() {
		if (controller == null) {
			throw new IllegalStateException("Chat Translator is not initialized");
		}
		return controller;
	}
}

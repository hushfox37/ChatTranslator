package com.hushfox.chattranslator.client;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

final class ChatTranslatorCommands {
	private ChatTranslatorCommands() {
	}

	static void register(ClientTranslationController controller) {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommands.literal("chattranslate")
				.executes(context -> run(controller::status))
				.then(ClientCommands.literal("toggle").executes(context -> run(controller::toggle)))
				.then(ClientCommands.literal("reload").executes(context -> run(controller::reload)))
				.then(ClientCommands.literal("status").executes(context -> run(controller::status)))
				.then(ClientCommands.literal("test").executes(context -> run(controller::test)))
			)
		);
	}

	private static int run(Runnable command) {
		command.run();
		return 1;
	}
}

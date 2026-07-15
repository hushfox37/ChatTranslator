package com.hushfox.chattranslator.client;

import com.hushfox.chattranslator.client.mixin.ChatComponentAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;

import java.util.List;

final class ChatHudBridge {
	private static final int MAX_CHAT_MESSAGES = 100;
	private final Minecraft client;

	ChatHudBridge(Minecraft client) {
		this.client = client;
	}

	Handle insertBelow(Component original, Component content) {
		ChatComponent chat = client.gui.getChat();
		List<GuiMessage> messages = messages(chat);
		GuiMessage placeholder = message(content);
		int originalIndex = identityIndexOf(messages, original);
		messages.add(originalIndex < 0 ? 0 : originalIndex, placeholder);
		trim(messages);
		chat.rescaleChat();
		return new Handle(placeholder);
	}

	void show(Component content) {
		ChatComponent chat = client.gui.getChat();
		List<GuiMessage> messages = messages(chat);
		messages.addFirst(message(content));
		trim(messages);
		chat.rescaleChat();
	}

	void replace(Handle handle, Component content) {
		ChatComponent chat = client.gui.getChat();
		List<GuiMessage> messages = messages(chat);
		int index = identityIndexOf(messages, handle.message);
		if (index >= 0) {
			GuiMessage old = messages.get(index);
			messages.set(index, new GuiMessage(old.addedTime(), content, null, GuiMessageSource.SYSTEM_CLIENT, null));
			chat.rescaleChat();
		}
	}

	void remove(Handle handle) {
		ChatComponent chat = client.gui.getChat();
		List<GuiMessage> messages = messages(chat);
		int index = identityIndexOf(messages, handle.message);
		if (index >= 0) {
			messages.remove(index);
			chat.rescaleChat();
		}
	}

	private GuiMessage message(Component content) {
		return new GuiMessage(client.gui.getGuiTicks(), content, null, GuiMessageSource.SYSTEM_CLIENT, null);
	}

	private static List<GuiMessage> messages(ChatComponent chat) {
		return ((ChatComponentAccessor) chat).chatTranslator$getAllMessages();
	}

	private static int identityIndexOf(List<GuiMessage> messages, Component content) {
		for (int index = 0; index < messages.size(); index++) {
			if (messages.get(index).content() == content) {
				return index;
			}
		}
		return -1;
	}

	private static int identityIndexOf(List<GuiMessage> messages, GuiMessage target) {
		for (int index = 0; index < messages.size(); index++) {
			if (messages.get(index) == target) {
				return index;
			}
		}
		return -1;
	}

	private static void trim(List<GuiMessage> messages) {
		while (messages.size() > MAX_CHAT_MESSAGES) {
			messages.removeLast();
		}
	}

	record Handle(GuiMessage message) {
	}
}

package com.hushfox.chattranslator.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.util.Locale;

final class ServerIdentity {
	private ServerIdentity() {
	}

	static String current(Minecraft client) {
		ServerData server = client.getCurrentServer();
		if (server != null && server.ip != null && !server.ip.isBlank()) {
			return server.ip.trim().toLowerCase(Locale.ROOT);
		}
		if (client.isSingleplayer() && client.getSingleplayerServer() != null) {
			String levelName = client.getSingleplayerServer().getWorldData().getLevelName();
			return "singleplayer:" + levelName.trim().toLowerCase(Locale.ROOT);
		}
		return "unknown";
	}
}

package com.hushfox.chattranslator.config;

import com.google.gson.annotations.SerializedName;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ServerPermissions {
	@SerializedName("allowed_servers")
	private List<String> allowedServers = List.of();

	public boolean isAllowed(String serverId) {
		return normalized().contains(normalize(serverId));
	}

	public boolean allow(String serverId) {
		Set<String> servers = normalized();
		boolean changed = servers.add(normalize(serverId));
		allowedServers = List.copyOf(servers);
		return changed;
	}

	public boolean revoke(String serverId) {
		Set<String> servers = normalized();
		boolean changed = servers.remove(normalize(serverId));
		allowedServers = List.copyOf(servers);
		return changed;
	}

	public List<String> allowedServers() {
		return List.copyOf(normalized());
	}

	public static String normalize(String serverId) {
		if (serverId == null || serverId.isBlank()) {
			throw new IllegalArgumentException("serverId must not be blank");
		}
		return serverId.trim().toLowerCase(Locale.ROOT);
	}

	private LinkedHashSet<String> normalized() {
		LinkedHashSet<String> result = new LinkedHashSet<>();
		if (allowedServers != null) {
			for (String server : allowedServers) {
				if (server != null && !server.isBlank()) {
					result.add(normalize(server));
				}
			}
		}
		return result;
	}
}

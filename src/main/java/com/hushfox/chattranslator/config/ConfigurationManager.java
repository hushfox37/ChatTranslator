package com.hushfox.chattranslator.config;

import java.nio.file.Path;
import java.util.Optional;

public final class ConfigurationManager {
	private final Path configPath;
	private final Path permissionsPath;
	private TranslatorConfig config;
	private ServerPermissions permissions;
	private String configError;

	public ConfigurationManager(Path configDirectory) {
		configPath = configDirectory.resolve("chat_translator.json");
		permissionsPath = configDirectory.resolve("chat_translator_servers.json");
		permissions = new ServerPermissions();
		reload();
	}

	public synchronized boolean reload() {
		try {
			TranslatorConfig candidateConfig = JsonFileStore.loadOrCreate(
				configPath,
				TranslatorConfig.class,
				TranslatorConfig.defaults()
			);
			ServerPermissions candidatePermissions = JsonFileStore.loadOrCreate(
				permissionsPath,
				ServerPermissions.class,
				new ServerPermissions()
			);
			config = candidateConfig.validated();
			permissions = candidatePermissions;
			configError = null;
			return true;
		} catch (ConfigException exception) {
			configError = exception.getMessage();
			return false;
		}
	}

	public synchronized Optional<TranslatorConfig> config() {
		return Optional.ofNullable(config);
	}

	public synchronized Optional<String> configError() {
		return Optional.ofNullable(configError);
	}

	public synchronized boolean isServerAllowed(String serverId) {
		return permissions.isAllowed(serverId);
	}

	public synchronized boolean allowServer(String serverId) {
		boolean changed = permissions.allow(serverId);
		if (changed) {
			JsonFileStore.write(permissionsPath, permissions);
		}
		return changed;
	}

	public synchronized boolean revokeServer(String serverId) {
		boolean changed = permissions.revoke(serverId);
		if (changed) {
			JsonFileStore.write(permissionsPath, permissions);
		}
		return changed;
	}

	public Path configPath() {
		return configPath;
	}

	public Path permissionsPath() {
		return permissionsPath;
	}
}

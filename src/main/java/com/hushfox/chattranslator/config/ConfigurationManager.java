package com.hushfox.chattranslator.config;

import java.nio.file.Path;
import java.util.Optional;

public final class ConfigurationManager {
	private final Path configPath;
	private final Path permissionsPath;
	private TranslatorConfig config;
	private TranslatorConfig editableConfig;
	private ServerPermissions permissions;
	private ConfigException configError;

	public ConfigurationManager(Path configDirectory) {
		configPath = configDirectory.resolve("chat_translator.json");
		permissionsPath = configDirectory.resolve("chat_translator_servers.json");
		permissions = new ServerPermissions();
		reload();
	}

	public synchronized boolean reload() {
		editableConfig = null;
		try {
			TranslatorConfig candidateConfig = JsonFileStore.loadOrCreate(
				configPath,
				TranslatorConfig.class,
				TranslatorConfig.defaults()
			);
			editableConfig = candidateConfig;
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
			configError = exception;
			return false;
		}
	}

	public synchronized Optional<TranslatorConfig> config() {
		return Optional.ofNullable(config);
	}

	public synchronized Optional<String> configError() {
		return Optional.ofNullable(configError).map(Throwable::getMessage);
	}

	public synchronized Optional<ConfigException> configFailure() {
		return Optional.ofNullable(configError);
	}

	public synchronized TranslatorConfig editableConfig() {
		return editableConfig == null ? TranslatorConfig.defaults() : editableConfig;
	}

	public synchronized void saveConfig(TranslatorConfig value) {
		JsonFileStore.write(configPath, value);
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

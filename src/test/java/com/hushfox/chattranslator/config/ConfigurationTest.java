package com.hushfox.chattranslator.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationTest {
	@TempDir
	Path directory;

	@Test
	void validatesProviderSpecificFields() {
		TranslatorConfig valid = new TranslatorConfig(
			true,
			"openai",
			"zh-CN",
			15,
			2,
			100,
			new ProviderSettings("https://example.com/v1", "", "model")
		);

		assertEquals(ProviderType.OPENAI, valid.validated().providerType());
		assertThrows(ConfigException.class, () -> TranslatorConfig.defaults().validated());
	}

	@Test
	void createsSeparateConfigAndPermissionFiles() {
		ConfigurationManager manager = new ConfigurationManager(directory);

		assertTrue(Files.exists(directory.resolve("chat_translator.json")));
		assertTrue(Files.exists(directory.resolve("chat_translator_servers.json")));
		assertTrue(manager.config().isEmpty());
		assertTrue(manager.configError().isPresent());
		assertTrue(read("chat_translator.json").contains("\"provider_settings\""));
		assertFalse(read("chat_translator.json").contains("\"allowed_servers\""));
		assertTrue(read("chat_translator_servers.json").contains("\"allowed_servers\""));
	}

	@Test
	void persistsNormalizedServerPermissions() {
		ConfigurationManager manager = new ConfigurationManager(directory);

		assertTrue(manager.allowServer(" Example.COM:25565 "));
		assertTrue(manager.isServerAllowed("example.com:25565"));
		assertFalse(manager.allowServer("EXAMPLE.COM:25565"));
		assertTrue(manager.revokeServer("example.com:25565"));
		assertFalse(manager.isServerAllowed("example.com:25565"));
	}

	private String read(String name) {
		try {
			return Files.readString(directory.resolve(name));
		} catch (java.io.IOException exception) {
			throw new AssertionError(exception);
		}
	}
}

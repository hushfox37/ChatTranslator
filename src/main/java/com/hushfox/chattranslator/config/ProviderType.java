package com.hushfox.chattranslator.config;

import java.util.Locale;

public enum ProviderType {
	OPENAI,
	DEEPL,
	LIBRETRANSLATE;

	public static ProviderType parse(String value) {
		if (value == null) {
			throw new ConfigException("provider is required", "chat_translator.config.error.provider_required");
		}

		try {
			return valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ConfigException(
				"provider must be openai, deepl, or libretranslate",
				"chat_translator.config.error.provider_invalid"
			);
		}
	}

	public String configValue() {
		return name().toLowerCase(Locale.ROOT);
	}
}

package com.hushfox.chattranslator.config;

import java.util.Locale;

public enum ProviderType {
	OPENAI,
	DEEPL,
	LIBRETRANSLATE;

	public static ProviderType parse(String value) {
		if (value == null) {
			throw new ConfigException("provider is required");
		}

		try {
			return valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ConfigException("provider must be openai, deepl, or libretranslate");
		}
	}

	public String configValue() {
		return name().toLowerCase(Locale.ROOT);
	}
}

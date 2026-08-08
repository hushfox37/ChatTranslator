package com.hushfox.chattranslator.config;

import com.google.gson.annotations.SerializedName;

import java.net.URI;

public record TranslatorConfig(
	boolean enabled,
	String provider,
	String language,
	@SerializedName("timeout_seconds") int timeoutSeconds,
	@SerializedName("max_concurrent_requests") int maxConcurrentRequests,
	@SerializedName("max_queued_messages") int maxQueuedMessages,
	@SerializedName("provider_settings") ProviderSettings providerSettings
) {
	public static TranslatorConfig defaults() {
		return new TranslatorConfig(
			true,
			"openai",
			"zh-CN",
			15,
			2,
			100,
			ProviderSettings.defaults(ProviderType.OPENAI)
		);
	}

	public ProviderType providerType() {
		return ProviderType.parse(provider);
	}

	public TranslatorConfig validated() {
		ProviderType type = providerType();
		if (language == null || language.isBlank()) {
			throw new ConfigException("language is required", "chat_translator.config.error.language_required");
		}
		if (timeoutSeconds < 5 || timeoutSeconds > 60) {
			throw new ConfigException("timeout_seconds must be between 5 and 60", "chat_translator.config.error.timeout_range");
		}
		if (maxConcurrentRequests < 1 || maxConcurrentRequests > 16) {
			throw new ConfigException(
				"max_concurrent_requests must be between 1 and 16",
				"chat_translator.config.error.concurrent_range"
			);
		}
		if (maxQueuedMessages < 1 || maxQueuedMessages > 1000) {
			throw new ConfigException(
				"max_queued_messages must be between 1 and 1000",
				"chat_translator.config.error.queue_range"
			);
		}
		if (providerSettings == null) {
			throw new ConfigException(
				"provider_settings is required",
				"chat_translator.config.error.provider_settings_required"
			);
		}

		if (enabled) {
			validateBaseUrl(providerSettings.baseUrl());
			if (type == ProviderType.OPENAI && providerSettings.model().isBlank()) {
				throw new ConfigException(
					"provider_settings.model is required for openai",
					"chat_translator.config.error.openai_model_required"
				);
			}
			if (type == ProviderType.DEEPL && providerSettings.apiKey().isBlank()) {
				throw new ConfigException(
					"provider_settings.api_key is required for deepl",
					"chat_translator.config.error.deepl_key_required"
				);
			}
		}

		return new TranslatorConfig(
			enabled,
			type.configValue(),
			language.trim(),
			timeoutSeconds,
			maxConcurrentRequests,
			maxQueuedMessages,
			providerSettings
		);
	}

	private static void validateBaseUrl(String value) {
		if (value.isBlank()) {
			throw new ConfigException(
				"provider_settings.base_url is required",
				"chat_translator.config.error.base_url_required"
			);
		}

		try {
			URI uri = URI.create(value);
			if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
				throw new ConfigException(
					"provider_settings.base_url must be an HTTP(S) URL",
					"chat_translator.config.error.base_url_http"
				);
			}
		} catch (IllegalArgumentException exception) {
			throw new ConfigException(
				"provider_settings.base_url is invalid",
				"chat_translator.config.error.base_url_invalid"
			);
		}
	}
}

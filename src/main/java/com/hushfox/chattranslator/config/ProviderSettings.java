package com.hushfox.chattranslator.config;

import com.google.gson.annotations.SerializedName;

public record ProviderSettings(
	@SerializedName("base_url") String baseUrl,
	@SerializedName("api_key") String apiKey,
	String model
) {
	public ProviderSettings {
		baseUrl = valueOrEmpty(baseUrl);
		apiKey = valueOrEmpty(apiKey);
		model = valueOrEmpty(model);
	}

	public static ProviderSettings empty() {
		return new ProviderSettings("", "", "");
	}

	public static ProviderSettings defaults(ProviderType provider) {
		return switch (provider) {
			case OPENAI -> new ProviderSettings("https://api.openai.com/v1", "", "");
			case DEEPL -> new ProviderSettings("https://api-free.deepl.com", "", "");
			case LIBRETRANSLATE -> new ProviderSettings("http://localhost:5000", "", "");
		};
	}

	private static String valueOrEmpty(String value) {
		return value == null ? "" : value.trim();
	}
}

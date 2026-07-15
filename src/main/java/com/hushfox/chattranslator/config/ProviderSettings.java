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

	private static String valueOrEmpty(String value) {
		return value == null ? "" : value.trim();
	}
}

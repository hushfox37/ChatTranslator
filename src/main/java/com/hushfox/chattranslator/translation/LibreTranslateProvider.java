package com.hushfox.chattranslator.translation;

import com.google.gson.JsonObject;
import com.hushfox.chattranslator.config.ProviderSettings;

import java.util.concurrent.CompletableFuture;

public final class LibreTranslateProvider implements TranslationProvider {
	private final HttpJsonSupport http;
	private final ProviderSettings settings;

	public LibreTranslateProvider(ProviderSettings settings, int timeoutSeconds) {
		this.settings = settings;
		http = new HttpJsonSupport(timeoutSeconds);
	}

	@Override
	public CompletableFuture<TranslationResult> translate(String text, String targetLanguage) {
		JsonObject body = requestBody(text, targetLanguage, settings.apiKey());
		return HttpJsonSupport.mapCancellable(
			http.post(HttpJsonSupport.endpoint(settings.baseUrl(), "/translate"), body, null),
			LibreTranslateProvider::parseResponse
		);
	}

	static JsonObject requestBody(String text, String targetLanguage, String apiKey) {
		JsonObject body = new JsonObject();
		body.addProperty("q", text);
		body.addProperty("source", "auto");
		body.addProperty("target", LanguageCodes.forLibreTranslate(targetLanguage));
		body.addProperty("format", "text");
		if (!apiKey.isBlank()) {
			body.addProperty("api_key", apiKey);
		}
		return body;
	}

	static TranslationResult parseResponse(JsonObject response) {
		try {
			return new TranslationResult(
				response.getAsJsonObject("detectedLanguage").get("language").getAsString(),
				response.get("translatedText").getAsString()
			);
		} catch (RuntimeException exception) {
			throw new TranslationException("LibreTranslate returned an invalid response");
		}
	}
}

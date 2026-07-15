package com.hushfox.chattranslator.translation;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hushfox.chattranslator.config.ProviderSettings;

import java.util.concurrent.CompletableFuture;

public final class DeepLTranslationProvider implements TranslationProvider {
	private final HttpJsonSupport http;
	private final ProviderSettings settings;

	public DeepLTranslationProvider(ProviderSettings settings, int timeoutSeconds) {
		this.settings = settings;
		http = new HttpJsonSupport(timeoutSeconds);
	}

	@Override
	public CompletableFuture<TranslationResult> translate(String text, String targetLanguage) {
		JsonObject body = requestBody(text, targetLanguage);
		return HttpJsonSupport.mapCancellable(
			http.post(
				HttpJsonSupport.endpoint(settings.baseUrl(), "/v2/translate"),
				body,
				"DeepL-Auth-Key " + settings.apiKey()
			),
			DeepLTranslationProvider::parseResponse
		);
	}

	static JsonObject requestBody(String text, String targetLanguage) {
		JsonObject body = new JsonObject();
		JsonArray texts = new JsonArray();
		texts.add(text);
		body.add("text", texts);
		body.addProperty("target_lang", LanguageCodes.forDeepL(targetLanguage));
		return body;
	}

	static TranslationResult parseResponse(JsonObject response) {
		try {
			JsonObject translation = response.getAsJsonArray("translations").get(0).getAsJsonObject();
			return new TranslationResult(
				translation.get("detected_source_language").getAsString(),
				translation.get("text").getAsString()
			);
		} catch (RuntimeException exception) {
			throw new TranslationException("DeepL returned an invalid response");
		}
	}
}

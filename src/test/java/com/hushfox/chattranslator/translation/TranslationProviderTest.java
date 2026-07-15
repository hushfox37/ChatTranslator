package com.hushfox.chattranslator.translation;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslationProviderTest {
	@Test
	void buildsProviderSpecificRequestsAndEndpoints() {
		var openAi = OpenAiTranslationProvider.requestBody("model", "hello", "zh-CN");
		var deepL = DeepLTranslationProvider.requestBody("hello", "zh-CN");
		var libre = LibreTranslateProvider.requestBody("hello", "zh-CN", "key");

		assertEquals("model", openAi.get("model").getAsString());
		assertTrue(openAi.getAsJsonArray("messages").get(1).getAsJsonObject().get("content").getAsString().contains("hello"));
		assertEquals("ZH-HANS", deepL.get("target_lang").getAsString());
		assertEquals("auto", libre.get("source").getAsString());
		assertEquals("zh", libre.get("target").getAsString());
		assertEquals("key", libre.get("api_key").getAsString());
		assertEquals("https://example.com/v1/chat/completions", HttpJsonSupport.endpoint("https://example.com/v1/", "/chat/completions"));
	}

	@Test
	void parsesOpenAiCompatibleResponse() {
		var response = JsonParser.parseString("""
			{"choices":[{"message":{"content":"{\\"detected_language\\":\\"en\\",\\"translation\\":\\"你好\\"}"}}]}
			""").getAsJsonObject();

		TranslationResult result = OpenAiTranslationProvider.parseResponse(response);

		assertEquals("en", result.detectedLanguage());
		assertEquals("你好", result.translatedText());
	}

	@Test
	void parsesDeepLResponse() {
		var response = JsonParser.parseString("""
			{"translations":[{"detected_source_language":"EN","text":"你好"}]}
			""").getAsJsonObject();

		TranslationResult result = DeepLTranslationProvider.parseResponse(response);

		assertEquals("EN", result.detectedLanguage());
		assertEquals("你好", result.translatedText());
	}

	@Test
	void parsesLibreTranslateResponse() {
		var response = JsonParser.parseString("""
			{"detectedLanguage":{"language":"en","confidence":100},"translatedText":"你好"}
			""").getAsJsonObject();

		TranslationResult result = LibreTranslateProvider.parseResponse(response);

		assertEquals("en", result.detectedLanguage());
		assertEquals("你好", result.translatedText());
	}

	@Test
	void mapsLanguageCodesAndRecognizesVariants() {
		assertEquals("ZH-HANS", LanguageCodes.forDeepL("zh-CN"));
		assertEquals("zh", LanguageCodes.forLibreTranslate("zh-CN"));
		assertTrue(new TranslationResult("ZH", "文本").sourceMatches("zh-CN"));
		assertFalse(new TranslationResult("EN", "text").sourceMatches("zh-CN"));
	}
}

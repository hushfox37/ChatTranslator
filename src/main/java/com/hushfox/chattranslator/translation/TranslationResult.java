package com.hushfox.chattranslator.translation;

import java.util.Locale;

public record TranslationResult(String detectedLanguage, String translatedText) {
	public TranslationResult {
		detectedLanguage = detectedLanguage == null ? "" : detectedLanguage.trim();
		if (translatedText == null || translatedText.isBlank()) {
			throw new TranslationException("Provider returned an empty translation");
		}
	}

	public boolean sourceMatches(String targetLanguage) {
		return primaryLanguage(detectedLanguage).equals(primaryLanguage(targetLanguage));
	}

	private static String primaryLanguage(String language) {
		String normalized = language == null ? "" : language.trim().replace('_', '-').toLowerCase(Locale.ROOT);
		int separator = normalized.indexOf('-');
		return separator < 0 ? normalized : normalized.substring(0, separator);
	}
}

package com.hushfox.chattranslator.translation;

import java.util.Locale;

public final class LanguageCodes {
	private LanguageCodes() {
	}

	public static String forDeepL(String language) {
		String normalized = normalize(language);
		return switch (normalized) {
			case "zh-cn", "zh-hans" -> "ZH-HANS";
			case "zh-tw", "zh-hk", "zh-hant" -> "ZH-HANT";
			default -> normalized.toUpperCase(Locale.ROOT);
		};
	}

	public static String forLibreTranslate(String language) {
		String normalized = normalize(language);
		int separator = normalized.indexOf('-');
		return separator < 0 ? normalized : normalized.substring(0, separator);
	}

	private static String normalize(String language) {
		if (language == null || language.isBlank()) {
			throw new TranslationException("Target language is missing");
		}
		return language.trim().replace('_', '-').toLowerCase(Locale.ROOT);
	}
}

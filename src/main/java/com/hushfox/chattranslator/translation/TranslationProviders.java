package com.hushfox.chattranslator.translation;

import com.hushfox.chattranslator.config.ProviderType;
import com.hushfox.chattranslator.config.TranslatorConfig;

public final class TranslationProviders {
	private TranslationProviders() {
	}

	public static TranslationProvider create(TranslatorConfig config) {
		return switch (config.providerType()) {
			case OPENAI -> new OpenAiTranslationProvider(config.providerSettings(), config.timeoutSeconds());
			case DEEPL -> new DeepLTranslationProvider(config.providerSettings(), config.timeoutSeconds());
			case LIBRETRANSLATE -> new LibreTranslateProvider(config.providerSettings(), config.timeoutSeconds());
		};
	}
}

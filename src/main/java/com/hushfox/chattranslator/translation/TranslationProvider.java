package com.hushfox.chattranslator.translation;

import java.util.concurrent.CompletableFuture;

public interface TranslationProvider extends AutoCloseable {
	CompletableFuture<TranslationResult> translate(String text, String targetLanguage);

	@Override
	default void close() {
	}
}

package com.hushfox.chattranslator.translation;

import com.hushfox.chattranslator.message.PreparedMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslationServiceTest {
	@Test
	void translatesEveryDuplicateMessageWithoutCaching() {
		AtomicInteger calls = new AtomicInteger();
		TranslationProvider provider = (text, language) -> {
			calls.incrementAndGet();
			return CompletableFuture.completedFuture(new TranslationResult("en", "你好 __CT_URL_0__"));
		};
		TranslationService service = new TranslationService(provider, 2, 10);
		PreparedMessage message = new PreparedMessage("hello __CT_URL_0__", List.of("https://example.com"));

		TranslatedMessage first = service.translate(message, "zh-CN").join();
		TranslatedMessage second = service.translate(message, "zh-CN").join();

		assertEquals(2, calls.get());
		assertEquals("你好 https://example.com", first.text());
		assertEquals("你好 https://example.com", second.text());
		assertFalse(first.sourceMatchesTarget());
	}

	@Test
	void propagatesCancellationToTheProviderRequest() {
		CompletableFuture<TranslationResult> providerRequest = new CompletableFuture<>();
		TranslationProvider provider = (text, language) -> providerRequest;
		TranslationService service = new TranslationService(provider, 1, 10);

		service.translate(new PreparedMessage("hello", List.of()), "zh-CN");
		service.cancelAll();

		assertTrue(providerRequest.isCancelled());
	}
}

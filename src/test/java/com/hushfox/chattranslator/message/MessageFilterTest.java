package com.hushfox.chattranslator.message;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageFilterTest {
	@Test
	void skipsMessagesWithoutNaturalLanguage() {
		assertTrue(MessageFilter.prepare("  ").isEmpty());
		assertTrue(MessageFilter.prepare("123 !!!").isEmpty());
		assertTrue(MessageFilter.prepare("https://example.com/path").isEmpty());
	}

	@Test
	void protectsAndRestoresUrlsInNaturalLanguage() {
		PreparedMessage message = MessageFilter.prepare("Read https://example.com/a?b=1 now").orElseThrow();

		assertEquals("Read __CT_URL_0__ now", message.text());
		assertEquals("请立即阅读 https://example.com/a?b=1", message.restoreUrls("请立即阅读 __CT_URL_0__"));
	}

	@Test
	void removesMinecraftFormattingCodes() {
		PreparedMessage message = MessageFilter.prepare("§aHello §lworld").orElseThrow();

		assertEquals("Hello world", message.text());
	}
}

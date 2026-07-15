package com.hushfox.chattranslator.message;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextChunkerTest {
	@Test
	void leavesShortTextUntouched() {
		assertEquals(List.of("line one\nline two"), TextChunker.split("line one\nline two"));
	}

	@Test
	void splitsLongTextWithoutExceedingLimit() {
		String text = ("paragraph words ").repeat(300);

		List<String> chunks = TextChunker.split(text);

		assertTrue(chunks.size() > 1);
		assertTrue(chunks.stream().allMatch(chunk -> chunk.length() <= TextChunker.MAX_CHARS));
	}
}

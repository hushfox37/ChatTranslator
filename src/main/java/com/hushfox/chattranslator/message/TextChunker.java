package com.hushfox.chattranslator.message;

import java.util.ArrayList;
import java.util.List;

public final class TextChunker {
	public static final int MAX_CHARS = 2000;

	private TextChunker() {
	}

	public static List<String> split(String text) {
		if (text.length() <= MAX_CHARS) {
			return List.of(text);
		}

		ArrayList<String> chunks = new ArrayList<>();
		int start = 0;
		while (start < text.length()) {
			int end = Math.min(start + MAX_CHARS, text.length());
			if (end < text.length()) {
				int paragraph = text.lastIndexOf('\n', end);
				int whitespace = text.lastIndexOf(' ', end);
				int boundary = Math.max(paragraph, whitespace);
				if (boundary > start) {
					end = boundary;
				}
			}
			String chunk = text.substring(start, end).trim();
			if (!chunk.isEmpty()) {
				chunks.add(chunk);
			}
			start = end;
			while (start < text.length() && Character.isWhitespace(text.charAt(start))) {
				start++;
			}
		}
		return List.copyOf(chunks);
	}
}

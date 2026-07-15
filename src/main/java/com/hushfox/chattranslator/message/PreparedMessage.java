package com.hushfox.chattranslator.message;

import java.util.List;

public record PreparedMessage(String text, List<String> urls) {
	public PreparedMessage {
		urls = List.copyOf(urls);
	}

	public String restoreUrls(String translatedText) {
		String restored = translatedText;
		for (int index = 0; index < urls.size(); index++) {
			restored = restored.replace("__CT_URL_" + index + "__", urls.get(index));
		}
		return restored;
	}
}

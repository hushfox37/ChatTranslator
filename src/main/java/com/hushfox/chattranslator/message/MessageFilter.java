package com.hushfox.chattranslator.message;

import java.util.ArrayList;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MessageFilter {
	private static final Pattern FORMATTING_CODE = Pattern.compile("§.");
	private static final Pattern URL = Pattern.compile("https?://\\S+", Pattern.CASE_INSENSITIVE);

	private MessageFilter() {
	}

	public static Optional<PreparedMessage> prepare(String rawText) {
		if (rawText == null) {
			return Optional.empty();
		}

		String text = FORMATTING_CODE.matcher(rawText).replaceAll("").trim();
		if (text.isEmpty()) {
			return Optional.empty();
		}

		Matcher matcher = URL.matcher(text);
		ArrayList<String> urls = new ArrayList<>();
		StringBuilder protectedText = new StringBuilder();
		while (matcher.find()) {
			String placeholder = "__CT_URL_" + urls.size() + "__";
			urls.add(matcher.group());
			matcher.appendReplacement(protectedText, Matcher.quoteReplacement(placeholder));
		}
		matcher.appendTail(protectedText);

		String naturalLanguage = URL.matcher(text).replaceAll("");
		if (naturalLanguage.codePoints().noneMatch(Character::isLetter)) {
			return Optional.empty();
		}

		return Optional.of(new PreparedMessage(protectedText.toString(), urls));
	}
}

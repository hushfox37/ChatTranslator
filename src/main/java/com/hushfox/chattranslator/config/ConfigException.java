package com.hushfox.chattranslator.config;

public final class ConfigException extends RuntimeException {
	private final String translationKey;
	private final Object[] translationArguments;

	public ConfigException(String message) {
		this(message, "chat_translator.config.error.detail", new Object[]{message});
	}

	public ConfigException(String message, Throwable cause) {
		this(message, cause, "chat_translator.config.error.detail", message);
	}

	public ConfigException(String message, String translationKey, Object... translationArguments) {
		this(message, null, translationKey, translationArguments);
	}

	public ConfigException(String message, Throwable cause, String translationKey, Object... translationArguments) {
		super(message, cause);
		this.translationKey = translationKey;
		this.translationArguments = translationArguments.clone();
	}

	public String translationKey() {
		return translationKey;
	}

	public Object[] translationArguments() {
		return translationArguments.clone();
	}
}

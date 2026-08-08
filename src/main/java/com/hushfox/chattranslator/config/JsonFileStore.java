package com.hushfox.chattranslator.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class JsonFileStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private JsonFileStore() {
	}

	public static <T> T loadOrCreate(Path path, Class<T> type, T defaults) {
		try {
			Files.createDirectories(path.getParent());
			if (Files.notExists(path)) {
				write(path, defaults);
				return defaults;
			}
			T value = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), type);
			if (value == null) {
				throw new ConfigException(
					path.getFileName() + " is empty",
					"chat_translator.config.error.file_empty",
					path.getFileName().toString()
				);
			}
			return value;
		} catch (IOException | JsonParseException exception) {
			throw new ConfigException(
				"Could not read " + path.getFileName(),
				exception,
				"chat_translator.config.error.file_read",
				path.getFileName().toString()
			);
		}
	}

	public static void write(Path path, Object value) {
		try {
			Files.createDirectories(path.getParent());
			Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
			Files.writeString(temporary, GSON.toJson(value) + System.lineSeparator(), StandardCharsets.UTF_8);
			try {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (IOException unsupportedAtomicMove) {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException exception) {
			throw new ConfigException(
				"Could not write " + path.getFileName(),
				exception,
				"chat_translator.config.error.file_write",
				path.getFileName().toString()
			);
		}
	}
}

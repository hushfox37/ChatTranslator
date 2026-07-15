package com.hushfox.chattranslator.translation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

final class HttpJsonSupport {
	static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

	private final HttpClient client;
	private final Duration timeout;

	HttpJsonSupport(int timeoutSeconds) {
		timeout = Duration.ofSeconds(timeoutSeconds);
		client = HttpClient.newBuilder().connectTimeout(timeout).build();
	}

	CompletableFuture<JsonObject> post(String url, JsonObject body, String authorization) {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
			.timeout(timeout)
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)));
		if (authorization != null && !authorization.isBlank()) {
			request.header("Authorization", authorization);
		}

		CompletableFuture<HttpResponse<String>> response = client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString());
		CompletableFuture<JsonObject> result = new CompletableFuture<>();
		response.whenComplete((value, error) -> {
			if (result.isDone()) {
				return;
			}
			if (error != null) {
				result.completeExceptionally(sanitize(error));
				return;
			}
			try {
				result.complete(parseObject(requireSuccess(value)));
			} catch (RuntimeException exception) {
				result.completeExceptionally(exception);
			}
		});
		result.whenComplete((value, error) -> {
			if (result.isCancelled()) {
				response.cancel(true);
			}
		});
		return result;
	}

	static <T, R> CompletableFuture<R> mapCancellable(CompletableFuture<T> source, Function<T, R> mapper) {
		CompletableFuture<R> result = new CompletableFuture<>();
		source.whenComplete((value, error) -> {
			if (result.isDone()) {
				return;
			}
			if (error != null) {
				result.completeExceptionally(error);
				return;
			}
			try {
				result.complete(mapper.apply(value));
			} catch (RuntimeException exception) {
				result.completeExceptionally(exception);
			}
		});
		result.whenComplete((value, error) -> {
			if (result.isCancelled()) {
				source.cancel(true);
			}
		});
		return result;
	}

	static String endpoint(String baseUrl, String path) {
		return baseUrl.replaceAll("/+$", "") + path;
	}

	private static String requireSuccess(HttpResponse<String> response) {
		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			throw new TranslationException("HTTP " + response.statusCode());
		}
		return response.body();
	}

	private static JsonObject parseObject(String body) {
		try {
			return GSON.fromJson(body, JsonObject.class);
		} catch (JsonParseException exception) {
			throw new TranslationException("Provider returned invalid JSON", exception);
		}
	}

	private static TranslationException sanitize(Throwable error) {
		Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
		if (cause instanceof TranslationException translationException) {
			return translationException;
		}
		if (cause instanceof java.net.http.HttpTimeoutException) {
			return new TranslationException("Request timed out");
		}
		return new TranslationException("Request failed");
	}
}

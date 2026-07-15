package com.hushfox.chattranslator.translation;

import com.hushfox.chattranslator.message.PreparedMessage;
import com.hushfox.chattranslator.message.TextChunker;
import com.hushfox.chattranslator.queue.TranslationJobQueue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

public final class TranslationService implements AutoCloseable {
	private final TranslationProvider provider;
	private final TranslationJobQueue queue;

	public TranslationService(TranslationProvider provider, int maxConcurrent, int maxQueued) {
		this.provider = provider;
		queue = new TranslationJobQueue(maxConcurrent, maxQueued);
	}

	public CompletableFuture<TranslatedMessage> translate(PreparedMessage message, String targetLanguage) {
		return queue.submit(() -> translateChunks(TextChunker.split(message.text()), targetLanguage))
			.thenApply(results -> {
				boolean sameLanguage = results.stream().allMatch(result -> result.sourceMatches(targetLanguage));
				String translated = String.join("\n", results.stream().map(TranslationResult::translatedText).toList());
				return new TranslatedMessage(message.restoreUrls(translated), sameLanguage);
			});
	}

	public void cancelAll() {
		queue.cancelAll();
	}

	public int activeCount() {
		return queue.activeCount();
	}

	public int queuedCount() {
		return queue.queuedCount();
	}

	@Override
	public void close() {
		queue.close();
		provider.close();
	}

	private CompletableFuture<List<TranslationResult>> translateChunks(List<String> chunks, String targetLanguage) {
		CompletableFuture<List<TranslationResult>> result = new CompletableFuture<>();
		AtomicReference<CompletableFuture<TranslationResult>> activeRequest = new AtomicReference<>();
		translateChunk(chunks, targetLanguage, 0, new ArrayList<>(), activeRequest, result);
		result.whenComplete((value, error) -> {
			if (result.isCancelled()) {
				CompletableFuture<TranslationResult> request = activeRequest.get();
				if (request != null) {
					request.cancel(true);
				}
			}
		});
		return result;
	}

	private void translateChunk(
		List<String> chunks,
		String targetLanguage,
		int index,
		ArrayList<TranslationResult> results,
		AtomicReference<CompletableFuture<TranslationResult>> activeRequest,
		CompletableFuture<List<TranslationResult>> outcome
	) {
		if (outcome.isDone()) {
			return;
		}
		if (index == chunks.size()) {
			outcome.complete(List.copyOf(results));
			return;
		}

		CompletableFuture<TranslationResult> request = provider.translate(chunks.get(index), targetLanguage);
		activeRequest.set(request);
		request.whenComplete((translation, error) -> {
			if (outcome.isDone()) {
				return;
			}
			if (error != null) {
				outcome.completeExceptionally(error);
				return;
			}
			results.add(translation);
			translateChunk(chunks, targetLanguage, index + 1, results, activeRequest, outcome);
		});
	}
}

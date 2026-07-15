package com.hushfox.chattranslator.queue;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslationJobQueueTest {
	@Test
	void enforcesConcurrentAndQueuedLimitsInOrder() {
		TranslationJobQueue queue = new TranslationJobQueue(2, 1);
		AtomicInteger starts = new AtomicInteger();
		CompletableFuture<String> firstWork = new CompletableFuture<>();
		CompletableFuture<String> secondWork = new CompletableFuture<>();
		CompletableFuture<String> thirdWork = new CompletableFuture<>();

		CompletableFuture<String> first = queue.submit(() -> started(starts, firstWork));
		queue.submit(() -> started(starts, secondWork));
		CompletableFuture<String> third = queue.submit(() -> started(starts, thirdWork));
		CompletableFuture<String> rejected = queue.submit(() -> CompletableFuture.completedFuture("never"));

		assertEquals(2, starts.get());
		assertEquals(1, queue.queuedCount());
		CompletionException rejection = org.junit.jupiter.api.Assertions.assertThrows(CompletionException.class, rejected::join);
		assertInstanceOf(QueueFullException.class, rejection.getCause());

		firstWork.complete("one");
		assertEquals("one", first.join());
		assertEquals(3, starts.get());
		thirdWork.complete("three");
		assertEquals("three", third.join());
	}

	@Test
	void cancelsActiveAndQueuedJobs() {
		TranslationJobQueue queue = new TranslationJobQueue(1, 2);
		CompletableFuture<String> work = new CompletableFuture<>();
		CompletableFuture<String> active = queue.submit(() -> work);
		CompletableFuture<String> queued = queue.submit(() -> CompletableFuture.completedFuture("queued"));

		queue.cancelAll();

		assertTrue(active.isCancelled());
		assertTrue(queued.isCancelled());
		assertTrue(work.isCancelled());
	}

	private static <T> CompletableFuture<T> started(AtomicInteger starts, CompletableFuture<T> work) {
		starts.incrementAndGet();
		return work;
	}
}

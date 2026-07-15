package com.hushfox.chattranslator.queue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class TranslationJobQueue implements AutoCloseable {
	private final int maxConcurrent;
	private final int maxQueued;
	private final ArrayDeque<Task<?>> pending = new ArrayDeque<>();
	private final Set<Task<?>> activeTasks = new HashSet<>();
	private boolean closed;

	public TranslationJobQueue(int maxConcurrent, int maxQueued) {
		if (maxConcurrent < 1 || maxQueued < 1) {
			throw new IllegalArgumentException("Queue limits must be positive");
		}
		this.maxConcurrent = maxConcurrent;
		this.maxQueued = maxQueued;
	}

	public <T> CompletableFuture<T> submit(Supplier<CompletableFuture<T>> operation) {
		Task<T> task = new Task<>(operation);
		boolean startNow;
		synchronized (this) {
			if (closed) {
				return CompletableFuture.failedFuture(new CancellationException("Queue is closed"));
			}
			startNow = activeTasks.size() < maxConcurrent;
			if (startNow) {
				activeTasks.add(task);
			} else if (pending.size() < maxQueued) {
				pending.addLast(task);
			} else {
				return CompletableFuture.failedFuture(new QueueFullException());
			}
		}

		if (startNow) {
			start(task);
		}
		return task.result;
	}

	public void cancelAll() {
		ArrayList<Task<?>> tasks;
		synchronized (this) {
			tasks = new ArrayList<>(pending);
			tasks.addAll(activeTasks);
			pending.clear();
		}
		tasks.forEach(Task::cancel);
	}

	public synchronized int queuedCount() {
		return pending.size();
	}

	public synchronized int activeCount() {
		return activeTasks.size();
	}

	@Override
	public void close() {
		synchronized (this) {
			closed = true;
		}
		cancelAll();
	}

	private <T> void start(Task<T> task) {
		CompletableFuture<T> delegate;
		try {
			delegate = task.operation.get();
		} catch (RuntimeException exception) {
			delegate = CompletableFuture.failedFuture(exception);
		}
		task.delegate = delegate;
		if (task.result.isCancelled()) {
			delegate.cancel(true);
		}
		delegate.whenComplete((value, error) -> finish(task, value, error));
	}

	@SuppressWarnings("unchecked")
	private <T> void finish(Task<T> task, T value, Throwable error) {
		Task<?> next;
		synchronized (this) {
			activeTasks.remove(task);
			next = closed ? null : pending.pollFirst();
			if (next != null) {
				activeTasks.add(next);
			}
		}

		if (!task.result.isDone()) {
			if (error == null) {
				task.result.complete(value);
			} else {
				task.result.completeExceptionally(error);
			}
		}
		if (next != null) {
			start((Task<Object>) next);
		}
	}

	private static final class Task<T> {
		private final Supplier<CompletableFuture<T>> operation;
		private final CompletableFuture<T> result = new CompletableFuture<>();
		private volatile CompletableFuture<T> delegate;

		private Task(Supplier<CompletableFuture<T>> operation) {
			this.operation = operation;
		}

		private void cancel() {
			result.cancel(false);
			CompletableFuture<T> running = delegate;
			if (running != null) {
				running.cancel(true);
			}
		}
	}
}
